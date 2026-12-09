package com.jagrosh.discordipc.entities.pipe;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.abort;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jagrosh.discordipc.IPCClient;
import com.jagrosh.discordipc.entities.Packet;
import java.io.EOFException;
import java.io.IOException;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/**
 * Exercises {@link UnixPipe} against a fake Discord server listening on a real Unix-domain socket.
 */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class UnixPipeTest {
   private record Frame(int opcode, String body) {
   }

   @TempDir
   Path directory;

   private final IPCClient client = new IPCClient(1L);
   private ServerSocketChannel server;
   private Path socketPath;
   private UnixPipe pipe;
   private SocketChannel peer;

   @BeforeEach
   void startServer() {
      this.socketPath = this.directory.resolve("ipc");
      try {
         this.server = ServerSocketChannel.open(StandardProtocolFamily.UNIX);
         this.server.bind(UnixDomainSocketAddress.of(this.socketPath));
      } catch (IOException | UnsupportedOperationException failure) {
         abort("Unix domain sockets are not usable here: " + failure);
      }
   }

   @AfterEach
   void stopEverything() throws IOException {
      if (this.pipe != null) {
         try {
            this.pipe.close();
         } catch (IOException ignored) {
         }
      }
      if (this.peer != null) {
         this.peer.close();
      }
      if (this.server != null) {
         this.server.close();
      }
   }

   private void connect() throws IOException {
      this.pipe = new UnixPipe(this.client, new HashMap<>(), this.socketPath.toFile());
      this.peer = this.server.accept();
      this.pipe.setStatus(PipeStatus.CONNECTED);
   }

   private ByteBuffer readExactly(int count) throws IOException {
      ByteBuffer buffer = ByteBuffer.allocate(count);
      while (buffer.hasRemaining()) {
         if (this.peer.read(buffer) < 0) {
            throw new EOFException("peer saw the pipe close");
         }
      }
      buffer.flip();
      return buffer;
   }

   private Frame readFrameFromPipe() throws IOException {
      ByteBuffer header = this.readExactly(8).order(ByteOrder.LITTLE_ENDIAN);
      int opcode = header.getInt();
      int length = header.getInt();
      byte[] body = new byte[length];
      this.readExactly(length).get(body);
      return new Frame(opcode, new String(body, StandardCharsets.UTF_8));
   }

   private void sendFrameToPipe(int opcode, String body) throws IOException {
      byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
      ByteBuffer buffer = ByteBuffer.allocate(8 + bytes.length).order(ByteOrder.LITTLE_ENDIAN);
      buffer.putInt(opcode).putInt(bytes.length).put(bytes).flip();
      while (buffer.hasRemaining()) {
         this.peer.write(buffer);
      }
   }

   // --- Connecting ----------------------------------------------------------------------------

   @Test
   void connectingToAMissingSocketFails() {
      Path missing = this.directory.resolve("nothing-here");
      assertThrows(IOException.class, () -> new UnixPipe(this.client, new HashMap<>(), missing.toFile()));
   }

   // --- Reading -------------------------------------------------------------------------------

   @Test
   void readDecodesAFrameSentByTheServer() throws IOException {
      this.connect();
      this.sendFrameToPipe(Packet.OpCode.FRAME.ordinal(), "{\"evt\":\"READY\",\"cmd\":\"DISPATCH\"}");
      Packet packet = this.pipe.read();
      assertEquals(Packet.OpCode.FRAME, packet.getOp());
      assertEquals("READY", packet.getJson().get("evt").getAsString());
   }

   @Test
   void readReturnsEveryKnownOpcode() throws IOException {
      this.connect();
      for (Packet.OpCode opcode : Packet.OpCode.values()) {
         this.sendFrameToPipe(opcode.ordinal(), "{}");
         assertEquals(opcode, this.pipe.read().getOp(), opcode.name());
      }
   }

   @Test
   void readRejectsAnOpcodeBeyondTheKnownRange() throws IOException {
      this.connect();
      this.sendFrameToPipe(Packet.OpCode.values().length, "{}");
      IOException failure = assertThrows(IOException.class, () -> this.pipe.read());
      assertEquals("Unknown IPC opcode: " + Packet.OpCode.values().length, failure.getMessage());
   }

   @Test
   void readRejectsANegativeOpcode() throws IOException {
      this.connect();
      this.sendFrameToPipe(-1, "{}");
      IOException failure = assertThrows(IOException.class, () -> this.pipe.read());
      assertEquals("Unknown IPC opcode: -1", failure.getMessage());
   }

   @Test
   void readReassemblesAHugeFrame() throws Exception {
      this.connect();
      String filler = "x".repeat(300_000);
      String body = "{\"data\":\"" + filler + "\"}";
      // Written from another thread: the frame is larger than the socket buffer.
      CompletableFuture<Void> sender = CompletableFuture.runAsync(() -> {
         try {
            this.sendFrameToPipe(Packet.OpCode.FRAME.ordinal(), body);
         } catch (IOException failure) {
            throw new IllegalStateException(failure);
         }
      });
      Packet packet = this.pipe.read();
      sender.get(10, TimeUnit.SECONDS);
      assertEquals(filler.length(), packet.getJson().get("data").getAsString().length());
   }

   @Test
   void readFailsOnceTheServerHangsUp() throws IOException {
      this.connect();
      this.peer.close();
      assertThrows(EOFException.class, () -> this.pipe.read());
   }

   @Test
   void readOnADisconnectedPipeFailsImmediately() throws IOException {
      this.connect();
      this.pipe.setStatus(PipeStatus.DISCONNECTED);
      IOException failure = assertThrows(IOException.class, () -> this.pipe.read());
      assertEquals("Disconnected!", failure.getMessage());
   }

   @Test
   void readOnAClosedPipeReturnsACloseMarker() throws IOException {
      this.connect();
      this.pipe.setStatus(PipeStatus.CLOSED);
      Packet packet = this.pipe.read();
      assertEquals(Packet.OpCode.CLOSE, packet.getOp());
      assertNull(packet.getJson());
   }

   // --- Writing -------------------------------------------------------------------------------

   @Test
   void sendProducesAFrameTheServerCanDecode() throws IOException {
      this.connect();
      JsonObject payload = new JsonObject();
      payload.addProperty("cmd", "SET_ACTIVITY");
      this.pipe.send(Packet.OpCode.FRAME, payload);
      Frame frame = this.readFrameFromPipe();
      assertEquals(Packet.OpCode.FRAME.ordinal(), frame.opcode());
      JsonObject body = JsonParser.parseString(frame.body()).getAsJsonObject();
      assertEquals("SET_ACTIVITY", body.get("cmd").getAsString());
      assertTrue(body.has("nonce"));
   }

   @Test
   void writeSendsTheBytesUnchanged() throws IOException {
      this.connect();
      byte[] bytes = {1, 2, 3, 4, 5, 6, 7, 8, 9};
      this.pipe.write(bytes);
      byte[] received = new byte[bytes.length];
      this.readExactly(bytes.length).get(received);
      assertArrayEquals(bytes, received);
   }

   @Test
   void consecutiveSendsArriveInOrder() throws IOException {
      this.connect();
      for (int index = 0; index < 5; index++) {
         JsonObject payload = new JsonObject();
         payload.addProperty("index", index);
         this.pipe.send(Packet.OpCode.FRAME, payload);
      }
      for (int index = 0; index < 5; index++) {
         JsonObject body = JsonParser.parseString(this.readFrameFromPipe().body()).getAsJsonObject();
         assertEquals(index, body.get("index").getAsInt());
      }
   }

   // --- Closing -------------------------------------------------------------------------------

   @Test
   void closeSendsACloseFrameAndMarksThePipeClosed() throws IOException {
      this.connect();
      this.pipe.close();
      assertEquals(PipeStatus.CLOSED, this.pipe.getStatus());
      assertEquals(Packet.OpCode.CLOSE.ordinal(), this.readFrameFromPipe().opcode());
   }

   @Test
   void closeShutsTheSocketSoTheServerSeesTheEnd() throws IOException {
      this.connect();
      this.pipe.close();
      this.readFrameFromPipe();
      assertEquals(-1, this.peer.read(ByteBuffer.allocate(1)));
   }

   @Test
   void closingTwiceSendsOnlyOneCloseFrame() throws IOException {
      this.connect();
      this.pipe.close();
      this.pipe.close();
      this.readFrameFromPipe();
      assertEquals(-1, this.peer.read(ByteBuffer.allocate(1)), "no second frame follows the first");
      assertEquals(PipeStatus.CLOSED, this.pipe.getStatus());
   }

   // --- mkdir ---------------------------------------------------------------------------------

   @Test
   void mkdirCreatesAMissingDirectory() throws IOException {
      this.connect();
      Path created = this.directory.resolve("fresh");
      assertTrue(this.pipe.mkdir(created.toString()));
      assertTrue(Files.isDirectory(created));
   }

   @Test
   void mkdirAcceptsAnExistingDirectory() throws IOException {
      this.connect();
      assertTrue(this.pipe.mkdir(this.directory.toString()));
   }

   @Test
   void mkdirDoesNotCreateMissingParents() throws IOException {
      this.connect();
      Path nested = this.directory.resolve("a").resolve("b");
      assertFalse(this.pipe.mkdir(nested.toString()));
      assertFalse(Files.exists(nested));
   }

   @Test
   void mkdirFailsWhenAFileIsInTheWay() throws IOException {
      this.connect();
      Path file = Files.writeString(this.directory.resolve("occupied"), "x");
      assertFalse(this.pipe.mkdir(file.toString()));
   }
}
