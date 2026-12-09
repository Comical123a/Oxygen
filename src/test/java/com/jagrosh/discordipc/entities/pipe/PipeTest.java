package com.jagrosh.discordipc.entities.pipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.jagrosh.discordipc.IPCClient;
import com.jagrosh.discordipc.IPCListener;
import com.jagrosh.discordipc.entities.Callback;
import com.jagrosh.discordipc.entities.Packet;
import com.jagrosh.discordipc.entities.User;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings({"rawtypes", "unchecked"})
class PipeTest {
   private final IPCClient client = new IPCClient(1L);
   private final HashMap callbacks = new HashMap();
   private FakePipe pipe;

   private static final class FakePipe extends Pipe {
      private final List<byte[]> written = new ArrayList<>();
      private IOException writeFailure;

      FakePipe(IPCClient client, HashMap callbacks) {
         super(client, callbacks);
      }

      @Override
      public Packet read() {
         throw new UnsupportedOperationException();
      }

      @Override
      public void write(byte[] packet) throws IOException {
         if (this.writeFailure != null) {
            throw this.writeFailure;
         }
         this.written.add(packet);
      }

      @Override
      public void registerApp(String applicationId, String command) {
      }

      @Override
      public void registerSteamGame(String applicationId, String steamId) {
      }

      @Override
      public void close() {
      }
   }

   private static final class RecordingListener implements IPCListener {
      private final List<Packet> sent = new ArrayList<>();
      private final List<Packet> received = new ArrayList<>();

      @Override
      public void onPacketSent(IPCClient client, Packet packet) {
         this.sent.add(packet);
      }

      @Override
      public void onPacketReceived(IPCClient client, Packet packet) {
         this.received.add(packet);
      }

      @Override
      public void onActivityJoin(IPCClient client, String secret) {
      }

      @Override
      public void onActivitySpectate(IPCClient client, String secret) {
      }

      @Override
      public void onActivityJoinRequest(IPCClient client, String secret, User user) {
      }

      @Override
      public void onReady(IPCClient client) {
      }

      @Override
      public void onClose(IPCClient client, JsonObject response) {
      }

      @Override
      public void onDisconnect(IPCClient client, Throwable cause) {
      }
   }

   @BeforeEach
   void createPipe() {
      this.pipe = new FakePipe(this.client, this.callbacks);
   }

   private JsonObject lastWrittenBody() {
      byte[] bytes = this.pipe.written.get(this.pipe.written.size() - 1);
      return JsonParser.parseString(new String(bytes, 8, bytes.length - 8, StandardCharsets.UTF_8)).getAsJsonObject();
   }

   private int lastWrittenOpcode() {
      byte[] bytes = this.pipe.written.get(this.pipe.written.size() - 1);
      return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).getInt(0);
   }

   // --- State ---------------------------------------------------------------------------------

   @Test
   void aNewPipeIsConnectingWithNoBuildOrUser() {
      assertEquals(PipeStatus.CONNECTING, this.pipe.getStatus());
      assertNull(this.pipe.getDiscordBuild());
      assertNull(this.pipe.getCurrentUser());
   }

   @Test
   void theStatusCanBeChanged() {
      this.pipe.setStatus(PipeStatus.CONNECTED);
      assertEquals(PipeStatus.CONNECTED, this.pipe.getStatus());
      this.pipe.setStatus(PipeStatus.CLOSED);
      assertEquals(PipeStatus.CLOSED, this.pipe.getStatus());
   }

   // --- send ----------------------------------------------------------------------------------

   @Test
   void sendWritesAnEncodedFrameToTheTransport() {
      JsonObject payload = new JsonObject();
      payload.addProperty("cmd", "SUBSCRIBE");
      this.pipe.send(Packet.OpCode.FRAME, payload);
      assertEquals(1, this.pipe.written.size());
      assertEquals(Packet.OpCode.FRAME.ordinal(), this.lastWrittenOpcode());
      assertEquals("SUBSCRIBE", this.lastWrittenBody().get("cmd").getAsString());
   }

   @Test
   void sendUsesTheRequestedOpcode() {
      for (Packet.OpCode opcode : Packet.OpCode.values()) {
         this.pipe.send(opcode, new JsonObject());
         assertEquals(opcode.ordinal(), this.lastWrittenOpcode(), opcode.name());
      }
   }

   @Test
   void sendStampsAUuidNonceOntoThePayload() {
      JsonObject payload = new JsonObject();
      this.pipe.send(Packet.OpCode.FRAME, payload);
      String nonce = this.lastWrittenBody().get("nonce").getAsString();
      assertEquals(nonce, UUID.fromString(nonce).toString());
      assertEquals(nonce, payload.get("nonce").getAsString(), "the caller's JSON object is stamped too");
   }

   @Test
   void everySendGetsADifferentNonce() {
      this.pipe.send(Packet.OpCode.FRAME, new JsonObject());
      String first = this.lastWrittenBody().get("nonce").getAsString();
      this.pipe.send(Packet.OpCode.FRAME, new JsonObject());
      String second = this.lastWrittenBody().get("nonce").getAsString();
      assertNotEquals(first, second);
   }

   @Test
   void sendRegistersANonEmptyCallbackUnderItsNonce() {
      Callback callback = new Callback(ignored -> { });
      this.pipe.send(Packet.OpCode.FRAME, new JsonObject(), callback);
      String nonce = this.lastWrittenBody().get("nonce").getAsString();
      assertEquals(1, this.callbacks.size());
      assertSame(callback, this.callbacks.get(nonce));
   }

   @Test
   void sendIgnoresNullAndEmptyCallbacks() {
      this.pipe.send(Packet.OpCode.FRAME, new JsonObject(), null);
      this.pipe.send(Packet.OpCode.FRAME, new JsonObject(), new Callback());
      assertTrue(this.callbacks.isEmpty());
   }

   @Test
   void sendEncodesTheBodyWithTheClientsEncoding() {
      this.client.setEncoding("UTF-16BE");
      JsonObject payload = new JsonObject();
      payload.addProperty("cmd", "X");
      this.pipe.send(Packet.OpCode.FRAME, payload);
      byte[] bytes = this.pipe.written.get(0);
      String body = new String(bytes, 8, bytes.length - 8, Charset.forName("UTF-16BE"));
      assertEquals(payload.toString(), body);
   }

   @Test
   void sendNotifiesTheListenerOfTheSentPacket() {
      RecordingListener listener = new RecordingListener();
      this.pipe.setListener(listener);
      JsonObject payload = new JsonObject();
      this.pipe.send(Packet.OpCode.FRAME, payload);
      assertEquals(1, listener.sent.size());
      assertEquals(Packet.OpCode.FRAME, listener.sent.get(0).getOp());
      assertSame(payload, listener.sent.get(0).getJson());
   }

   @Test
   void aFailedWriteMarksThePipeDisconnectedInsteadOfThrowing() {
      this.pipe.writeFailure = new IOException("pipe broken");
      this.pipe.setStatus(PipeStatus.CONNECTED);
      this.pipe.send(Packet.OpCode.FRAME, new JsonObject());
      assertEquals(PipeStatus.DISCONNECTED, this.pipe.getStatus());
   }

   @Test
   void aFailedWriteDoesNotNotifyTheListener() {
      RecordingListener listener = new RecordingListener();
      this.pipe.setListener(listener);
      this.pipe.writeFailure = new IOException("pipe broken");
      this.pipe.send(Packet.OpCode.FRAME, new JsonObject());
      assertTrue(listener.sent.isEmpty());
   }

   // --- receive -------------------------------------------------------------------------------

   @Test
   void receiveParsesThePayloadIntoAPacket() {
      byte[] payload = "{\"evt\":\"READY\",\"cmd\":\"DISPATCH\"}".getBytes(StandardCharsets.UTF_8);
      Packet packet = this.pipe.receive(Packet.OpCode.FRAME, payload);
      assertEquals(Packet.OpCode.FRAME, packet.getOp());
      assertEquals("READY", packet.getJson().get("evt").getAsString());
      assertEquals("DISPATCH", packet.getJson().get("cmd").getAsString());
   }

   @Test
   void receiveDecodesMultiByteCharacters() {
      byte[] payload = "{\"name\":\"世界\"}".getBytes(StandardCharsets.UTF_8);
      Packet packet = this.pipe.receive(Packet.OpCode.FRAME, payload);
      assertEquals("世界", packet.getJson().get("name").getAsString());
   }

   @Test
   void receiveNotifiesTheListenerOfTheReceivedPacket() {
      RecordingListener listener = new RecordingListener();
      this.pipe.setListener(listener);
      Packet packet = this.pipe.receive(Packet.OpCode.PING, "{}".getBytes(StandardCharsets.UTF_8));
      assertEquals(1, listener.received.size());
      assertSame(packet, listener.received.get(0));
   }

   @Test
   void receiveWorksWithoutAListener() {
      assertNotNull(this.pipe.receive(Packet.OpCode.PONG, "{}".getBytes(StandardCharsets.UTF_8)));
   }

   @Test
   void receiveRejectsMalformedJson() {
      assertThrows(JsonParseException.class,
         () -> this.pipe.receive(Packet.OpCode.FRAME, "{not json".getBytes(StandardCharsets.UTF_8)));
   }

   @Test
   void receivedPacketsKeepTheirOpcode() {
      for (Packet.OpCode opcode : Packet.OpCode.values()) {
         Packet packet = this.pipe.receive(opcode, "{}".getBytes(StandardCharsets.UTF_8));
         assertEquals(opcode, packet.getOp());
      }
   }
}
