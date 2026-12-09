package com.jagrosh.discordipc.entities.pipe;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.jagrosh.discordipc.entities.Packet;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.Channels;
import java.nio.channels.ReadableByteChannel;
import java.nio.channels.WritableByteChannel;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class IpcFrameCodecTest {
   private static byte[] frame(int opcode, byte[] body) {
      ByteBuffer buffer = ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN);
      buffer.putInt(opcode);
      buffer.putInt(body.length);
      buffer.put(body);
      return buffer.array();
   }

   private static byte[] headerOnly(int opcode, int length) {
      return ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(opcode).putInt(length).array();
   }

   private static ReadableByteChannel channel(byte[] bytes) {
      return Channels.newChannel(new ByteArrayInputStream(bytes));
   }

   /** A channel that hands over at most {@code chunk} bytes per read, like a slow socket. */
   private static ReadableByteChannel trickle(byte[] bytes, int chunk) {
      return new ReadableByteChannel() {
         private int position;

         @Override
         public int read(ByteBuffer target) {
            if (this.position >= bytes.length) {
               return -1;
            }
            int count = Math.min(Math.min(chunk, target.remaining()), bytes.length - this.position);
            target.put(bytes, this.position, count);
            this.position += count;
            return count;
         }

         @Override
         public boolean isOpen() {
            return true;
         }

         @Override
         public void close() {
         }
      };
   }

   private static WritableByteChannel writer(ByteArrayOutputStream sink, int chunk) {
      return new WritableByteChannel() {
         @Override
         public int write(ByteBuffer source) {
            int count = Math.min(chunk, source.remaining());
            byte[] bytes = new byte[count];
            source.get(bytes);
            sink.write(bytes, 0, count);
            return count;
         }

         @Override
         public boolean isOpen() {
            return true;
         }

         @Override
         public void close() {
         }
      };
   }

   // --- read ----------------------------------------------------------------------------------

   @Test
   void readsTheOpcodeAndBodyOfALittleEndianFrame() throws IOException {
      byte[] body = "{\"evt\":\"READY\"}".getBytes(StandardCharsets.UTF_8);
      IpcFrameCodec.Frame frame = IpcFrameCodec.read(channel(frame(1, body)));
      assertEquals(1, frame.opcode());
      assertArrayEquals(body, frame.body());
   }

   @Test
   void readsAFrameWithAnEmptyBody() throws IOException {
      IpcFrameCodec.Frame frame = IpcFrameCodec.read(channel(frame(3, new byte[0])));
      assertEquals(3, frame.opcode());
      assertEquals(0, frame.body().length);
   }

   @Test
   void readsConsecutiveFramesFromOneChannel() throws IOException {
      byte[] first = "one".getBytes(StandardCharsets.UTF_8);
      byte[] second = "second".getBytes(StandardCharsets.UTF_8);
      ByteArrayOutputStream both = new ByteArrayOutputStream();
      both.write(frame(1, first));
      both.write(frame(4, second));
      ReadableByteChannel input = channel(both.toByteArray());

      IpcFrameCodec.Frame a = IpcFrameCodec.read(input);
      IpcFrameCodec.Frame b = IpcFrameCodec.read(input);

      assertEquals(1, a.opcode());
      assertArrayEquals(first, a.body());
      assertEquals(4, b.opcode());
      assertArrayEquals(second, b.body());
   }

   @Test
   void reassemblesAFrameDeliveredOneByteAtATime() throws IOException {
      byte[] body = "slow and steady".getBytes(StandardCharsets.UTF_8);
      IpcFrameCodec.Frame frame = IpcFrameCodec.read(trickle(frame(1, body), 1));
      assertEquals(1, frame.opcode());
      assertArrayEquals(body, frame.body());
   }

   @Test
   void readsLargeBodies() throws IOException {
      byte[] body = new byte[200_000];
      for (int index = 0; index < body.length; index++) {
         body[index] = (byte)(index * 31);
      }
      IpcFrameCodec.Frame frame = IpcFrameCodec.read(trickle(frame(1, body), 4096));
      assertArrayEquals(body, frame.body());
   }

   @Test
   void interpretsTheOpcodeAsLittleEndian() throws IOException {
      // 0x00000100 little-endian is 256; interpreting it big-endian would give 65536.
      byte[] bytes = {0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00};
      assertEquals(256, IpcFrameCodec.read(channel(bytes)).opcode());
   }

   @Test
   void anEmptyStreamEndsInsideTheHeader() {
      assertThrows(EOFException.class, () -> IpcFrameCodec.read(channel(new byte[0])));
   }

   @Test
   void aTruncatedHeaderIsAnEndOfStreamError() {
      assertThrows(EOFException.class, () -> IpcFrameCodec.read(channel(new byte[] {1, 0, 0, 0, 5})));
   }

   @Test
   void aTruncatedBodyIsAnEndOfStreamError() {
      byte[] truncated = new byte[8 + 4];
      System.arraycopy(headerOnly(1, 10), 0, truncated, 0, 8);
      assertThrows(EOFException.class, () -> IpcFrameCodec.read(channel(truncated)));
   }

   @Test
   void aNegativeLengthIsRejected() {
      IOException failure = assertThrows(IOException.class, () -> IpcFrameCodec.read(channel(headerOnly(1, -1))));
      assertTrue(failure.getMessage().contains("exceeds Java array range"), failure.getMessage());
      assertFalse(failure instanceof EOFException);
   }

   @Test
   void aChannelThatReportsNoProgressIsAnError() {
      ReadableByteChannel stalled = new ReadableByteChannel() {
         @Override
         public int read(ByteBuffer target) {
            return 0;
         }

         @Override
         public boolean isOpen() {
            return true;
         }

         @Override
         public void close() {
         }
      };
      IOException failure = assertThrows(IOException.class, () -> IpcFrameCodec.read(stalled));
      assertFalse(failure instanceof EOFException);
      assertTrue(failure.getMessage().contains("no progress"), failure.getMessage());
   }

   @Test
   void readFullyFillsTheWholeBufferAcrossSeveralReads() throws IOException {
      ByteBuffer target = ByteBuffer.allocate(10);
      IpcFrameCodec.readFully(trickle(new byte[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10}, 3), target);
      assertFalse(target.hasRemaining());
      assertArrayEquals(new byte[] {1, 2, 3, 4, 5, 6, 7, 8, 9, 10}, target.array());
   }

   @Test
   void readFullyDoesNothingForAFullBuffer() throws IOException {
      ByteBuffer target = ByteBuffer.allocate(0);
      IpcFrameCodec.readFully(channel(new byte[] {1}), target);
      assertEquals(0, target.position());
   }

   // --- write ---------------------------------------------------------------------------------

   @Test
   void writeFullyWritesEveryByte() throws IOException {
      ByteArrayOutputStream sink = new ByteArrayOutputStream();
      byte[] data = {1, 2, 3, 4, 5, 6, 7};
      IpcFrameCodec.writeFully(Channels.newChannel(sink), data);
      assertArrayEquals(data, sink.toByteArray());
   }

   @Test
   void writeFullyKeepsGoingWhenTheChannelAcceptsFewBytesAtATime() throws IOException {
      ByteArrayOutputStream sink = new ByteArrayOutputStream();
      byte[] data = new byte[1000];
      for (int index = 0; index < data.length; index++) {
         data[index] = (byte)index;
      }
      IpcFrameCodec.writeFully(writer(sink, 7), data);
      assertArrayEquals(data, sink.toByteArray());
   }

   @Test
   void writeFullyOfNothingWritesNothing() throws IOException {
      ByteArrayOutputStream sink = new ByteArrayOutputStream();
      IpcFrameCodec.writeFully(writer(sink, 10), new byte[0]);
      assertEquals(0, sink.size());
   }

   @Test
   void aChannelThatClosesDuringAWriteIsAnEndOfStreamError() {
      WritableByteChannel closed = new WritableByteChannel() {
         @Override
         public int write(ByteBuffer source) {
            return -1;
         }

         @Override
         public boolean isOpen() {
            return false;
         }

         @Override
         public void close() {
         }
      };
      assertThrows(EOFException.class, () -> IpcFrameCodec.writeFully(closed, new byte[] {1}));
   }

   @Test
   void aWriterThatMakesNoProgressIsAnError() {
      WritableByteChannel stalled = new WritableByteChannel() {
         @Override
         public int write(ByteBuffer source) {
            return 0;
         }

         @Override
         public boolean isOpen() {
            return true;
         }

         @Override
         public void close() {
         }
      };
      IOException failure = assertThrows(IOException.class, () -> IpcFrameCodec.writeFully(stalled, new byte[] {1}));
      assertFalse(failure instanceof EOFException);
      assertTrue(failure.getMessage().contains("no progress"), failure.getMessage());
   }

   // --- Round trips with Packet ---------------------------------------------------------------

   @Test
   void aSerializedPacketReadsBackAsTheSameFrame() throws IOException {
      JsonObject payload = new JsonObject();
      payload.addProperty("cmd", "SET_ACTIVITY");
      payload.addProperty("name", "世界");
      Packet packet = new Packet(Packet.OpCode.FRAME, payload, "UTF-8");

      ByteArrayOutputStream wire = new ByteArrayOutputStream();
      IpcFrameCodec.writeFully(writer(wire, 5), packet.toBytes());
      IpcFrameCodec.Frame frame = IpcFrameCodec.read(channel(wire.toByteArray()));

      assertEquals(Packet.OpCode.FRAME.ordinal(), frame.opcode());
      assertEquals(payload.toString(), new String(frame.body(), StandardCharsets.UTF_8));
   }

   @Test
   void everyOpcodeSurvivesARoundTrip() throws IOException {
      for (Packet.OpCode opcode : Packet.OpCode.values()) {
         byte[] bytes = new Packet(opcode, new JsonObject(), "UTF-8").toBytes();
         IpcFrameCodec.Frame frame = IpcFrameCodec.read(channel(bytes));
         assertEquals(opcode.ordinal(), frame.opcode(), opcode.name());
         assertEquals("{}", new String(frame.body(), StandardCharsets.UTF_8));
      }
   }
}
