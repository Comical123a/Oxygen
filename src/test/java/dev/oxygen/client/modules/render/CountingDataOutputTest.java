package dev.oxygen.client.modules.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import org.junit.jupiter.api.Test;

class CountingDataOutputTest {
   @Test
   void fixedSizeWritesMatchARealDataOutputStream() throws IOException {
      CountingDataOutput counter = new CountingDataOutput();
      ByteArrayOutputStream sink = new ByteArrayOutputStream();
      DataOutputStream real = new DataOutputStream(sink);

      counter.write(7);                 real.write(7);
      counter.writeBoolean(true);       real.writeBoolean(true);
      counter.writeByte(1);             real.writeByte(1);
      counter.writeShort(2);            real.writeShort(2);
      counter.writeChar('x');           real.writeChar('x');
      counter.writeInt(3);              real.writeInt(3);
      counter.writeLong(4L);            real.writeLong(4L);
      counter.writeFloat(5.0F);         real.writeFloat(5.0F);
      counter.writeDouble(6.0);         real.writeDouble(6.0);
      byte[] block = new byte[10];
      counter.write(block);             real.write(block);
      counter.write(block, 2, 5);       real.write(block, 2, 5);
      counter.writeBytes("hello");      real.writeBytes("hello");

      assertEquals(sink.size(), counter.getByteCount());
   }

   @Test
   void startsAtZero() {
      assertEquals(0, new CountingDataOutput().getByteCount());
   }

   @Test
   void eachCallAccumulates() {
      CountingDataOutput counter = new CountingDataOutput();
      counter.writeInt(1);
      counter.writeInt(2);
      counter.writeLong(3L);
      assertEquals(16, counter.getByteCount());
   }

   @Test
   void characterization_stringWritersDoNotMatchDataOutputStream() throws IOException {
      // writeChars counts one byte per ASCII character (real: two), and writeUTF omits the
      // two-byte length prefix. Callers get an undercount, which matters if the number is
      // used to pre-size a buffer.
      CountingDataOutput counter = new CountingDataOutput();
      ByteArrayOutputStream sink = new ByteArrayOutputStream();
      DataOutputStream real = new DataOutputStream(sink);

      counter.writeChars("abc");
      real.writeChars("abc");
      assertEquals(3, counter.getByteCount());
      assertEquals(6, sink.size());

      CountingDataOutput utf = new CountingDataOutput();
      ByteArrayOutputStream utfSink = new ByteArrayOutputStream();
      utf.writeUTF("abc");
      new DataOutputStream(utfSink).writeUTF("abc");
      assertEquals(3, utf.getByteCount());
      assertNotEquals(utfSink.size(), utf.getByteCount());
      assertEquals(5, utfSink.size());
   }
}
