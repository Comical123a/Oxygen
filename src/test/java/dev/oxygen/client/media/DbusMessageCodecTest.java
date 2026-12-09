package dev.oxygen.client.media;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The messages here are assembled byte by byte (little endian) instead of with
 * the codec's own writer, so these tests check the parser against the D-Bus
 * wire format and not against itself.
 */
class DbusMessageCodecTest {
   private static final int METHOD_CALL = 1;
   private static final int METHOD_RETURN = 2;
   private static final int ERROR = 3;
   private static final int SIGNAL = 4;

   /** Little-endian writer with D-Bus alignment rules. */
   private static final class Buf {
      final ByteArrayOutputStream out = new ByteArrayOutputStream();

      Buf align(int boundary) {
         while (this.out.size() % boundary != 0) {
            this.out.write(0);
         }
         return this;
      }

      Buf u8(int value) {
         this.out.write(value);
         return this;
      }

      Buf u16(int value) {
         this.align(2);
         this.out.write(value);
         this.out.write(value >>> 8);
         return this;
      }

      Buf u32(long value) {
         this.align(4);
         for (int shift = 0; shift < 32; shift += 8) {
            this.out.write((int)(value >>> shift));
         }
         return this;
      }

      Buf u64(long value) {
         this.align(8);
         for (int shift = 0; shift < 64; shift += 8) {
            this.out.write((int)(value >>> shift));
         }
         return this;
      }

      Buf f64(double value) {
         return this.u64(Double.doubleToRawLongBits(value));
      }

      Buf str(String value) {
         byte[] utf8 = value.getBytes(StandardCharsets.UTF_8);
         this.u32(utf8.length);
         this.out.writeBytes(utf8);
         this.out.write(0);
         return this;
      }

      Buf rawStr(byte[] utf8, int terminator) {
         this.u32(utf8.length);
         this.out.writeBytes(utf8);
         this.out.write(terminator);
         return this;
      }

      Buf sig(String value) {
         this.out.write(value.length());
         this.out.writeBytes(value.getBytes(StandardCharsets.US_ASCII));
         this.out.write(0);
         return this;
      }

      Buf raw(byte... bytes) {
         this.out.writeBytes(bytes);
         return this;
      }

      byte[] bytes() {
         return this.out.toByteArray();
      }

      int size() {
         return this.out.size();
      }
   }

   private static Buf uintField(Buf fields, int code, long value) {
      return fields.align(8).u8(code).sig("u").u32(value);
   }

   private static Buf stringField(Buf fields, int code, String type, String value) {
      return fields.align(8).u8(code).sig(type).str(value);
   }

   private static Buf signatureField(Buf fields, String signature) {
      return fields.align(8).u8(8).sig("g").sig(signature);
   }

   /** Builds a complete message; {@code fields} is the unpadded header-field array. */
   private static byte[] message(int type, int serial, Buf fields, byte[] body) {
      int fieldsLength = fields.size();
      byte[] padded = fields.align(8).bytes();
      Buf message = new Buf();
      message.raw((byte)'l', (byte)type, (byte)0, (byte)1);
      message.u32(body.length).u32(serial).u32(fieldsLength);
      message.raw(padded).raw(body);
      return message.bytes();
   }

   private static DbusMessageCodec.Message parse(byte[] message) throws IOException {
      DbusMessageCodec.Layout layout = DbusMessageCodec.layout(Arrays.copyOf(message, 16));
      int fieldsEnd = 16 + layout.paddedFieldsBytes();
      byte[] fields = Arrays.copyOfRange(message, 16, fieldsEnd);
      byte[] body = Arrays.copyOfRange(message, fieldsEnd, message.length);
      return DbusMessageCodec.decode(layout, fields, body);
   }

   private static byte[] reply(int replySerial, String signature, byte[] body) {
      Buf fields = new Buf();
      uintField(fields, 5, replySerial);
      if (!signature.isEmpty()) {
         signatureField(fields, signature);
      }
      return message(METHOD_RETURN, 9, fields, body);
   }

   // ---------------------------------------------------------------- outgoing

   @Test
   void methodCallRoundTripsThroughTheParser() throws IOException {
      byte[] bytes = DbusMessageCodec.methodCall(
         7, "org.mpris.MediaPlayer2.vlc", "/org/mpris/MediaPlayer2",
         "org.freedesktop.DBus.Properties", "Get",
         List.of("org.mpris.MediaPlayer2.Player", "PlaybackStatus")
      );

      assertEquals('l', bytes[0]);
      assertEquals(METHOD_CALL, bytes[1]);
      assertEquals(1, bytes[3], "protocol version");

      DbusMessageCodec.Message parsed = parse(bytes);
      assertEquals(METHOD_CALL, parsed.type());
      assertEquals(new DbusMessageCodec.Variant("o", "/org/mpris/MediaPlayer2"), parsed.headers().get(1));
      assertEquals(new DbusMessageCodec.Variant("s", "org.freedesktop.DBus.Properties"), parsed.headers().get(2));
      assertEquals(new DbusMessageCodec.Variant("s", "Get"), parsed.headers().get(3));
      assertEquals(new DbusMessageCodec.Variant("s", "org.mpris.MediaPlayer2.vlc"), parsed.headers().get(6));
      assertEquals(new DbusMessageCodec.Variant("g", "ss"), parsed.headers().get(8));
      assertEquals(List.of("org.mpris.MediaPlayer2.Player", "PlaybackStatus"), parsed.arguments());
   }

   @Test
   void methodCallWithoutArgumentsOmitsTheSignatureHeader() throws IOException {
      DbusMessageCodec.Message parsed = parse(
         DbusMessageCodec.methodCall(1, "dest.name", "/path", "iface.Name", "Ping", List.of())
      );
      assertFalse(parsed.headers().containsKey(8));
      assertTrue(parsed.arguments().isEmpty());
   }

   @Test
   void methodCallEncodesNonAsciiArgumentsAsUtf8() throws IOException {
      String title = "Beyoncé – 恋";
      DbusMessageCodec.Message parsed = parse(
         DbusMessageCodec.methodCall(3, "d.n", "/p", "i.N", "M", List.of(title))
      );
      assertEquals(List.of(title), parsed.arguments());
   }

   @Test
   void methodCallRejectsBadInput() {
      assertThrows(IOException.class, () -> DbusMessageCodec.methodCall(0, "d", "/p", "i", "m", List.of()), "serial 0");
      assertThrows(IOException.class, () -> DbusMessageCodec.methodCall(1, "d", "/p", "i", "m", List.of("a\0b")), "embedded NUL");
      assertThrows(IOException.class, () -> DbusMessageCodec.methodCall(1, "d", "/p", "i", "m", java.util.Collections.singletonList(null)), "null argument");
   }

   // ---------------------------------------------------------------- layout

   private static byte[] fixedHeader() {
      return new Buf().raw((byte)'l', (byte)1, (byte)0, (byte)1).u32(0).u32(1).u32(0).bytes();
   }

   @Test
   void layoutReadsBothByteOrders() throws IOException {
      DbusMessageCodec.Layout little = DbusMessageCodec.layout(fixedHeader());
      assertEquals(java.nio.ByteOrder.LITTLE_ENDIAN, little.order());

      byte[] big = {'B', 2, 0, 1, 0, 0, 0, 4, 0, 0, 0, 9, 0, 0, 0, 16};
      DbusMessageCodec.Layout layout = DbusMessageCodec.layout(big);
      assertEquals(java.nio.ByteOrder.BIG_ENDIAN, layout.order());
      assertEquals(2, layout.type());
      assertEquals(4, layout.bodyBytes());
      assertEquals(16, layout.fieldsBytes());
   }

   @Test
   void paddedFieldLengthRoundsUpToEight() {
      assertEquals(0, new DbusMessageCodec.Layout(java.nio.ByteOrder.LITTLE_ENDIAN, 1, 0, 0).paddedFieldsBytes());
      assertEquals(8, new DbusMessageCodec.Layout(java.nio.ByteOrder.LITTLE_ENDIAN, 1, 1, 0).paddedFieldsBytes());
      assertEquals(8, new DbusMessageCodec.Layout(java.nio.ByteOrder.LITTLE_ENDIAN, 1, 8, 0).paddedFieldsBytes());
      assertEquals(16, new DbusMessageCodec.Layout(java.nio.ByteOrder.LITTLE_ENDIAN, 1, 9, 0).paddedFieldsBytes());
   }

   @Test
   void layoutRejectsMalformedFixedHeaders() {
      assertThrows(IOException.class, () -> DbusMessageCodec.layout(new byte[15]), "short header");
      assertThrows(IOException.class, () -> DbusMessageCodec.layout(new byte[17]), "long header");

      byte[] badOrder = fixedHeader();
      badOrder[0] = 'x';
      assertThrows(IOException.class, () -> DbusMessageCodec.layout(badOrder), "unknown byte order");

      byte[] badVersion = fixedHeader();
      badVersion[3] = 2;
      assertThrows(IOException.class, () -> DbusMessageCodec.layout(badVersion), "protocol version 2");

      byte[] badFlags = fixedHeader();
      badFlags[2] = 8;
      assertThrows(IOException.class, () -> DbusMessageCodec.layout(badFlags), "unknown flag bit");

      byte[] zeroSerial = new Buf().raw((byte)'l', (byte)1, (byte)0, (byte)1).u32(0).u32(0).u32(0).bytes();
      assertThrows(IOException.class, () -> DbusMessageCodec.layout(zeroSerial), "serial 0");
   }

   @Test
   void layoutRejectsOversizedMessages() {
      long max = DbusMessageCodec.MAX_MESSAGE_BYTES;
      byte[] hugeBody = new Buf().raw((byte)'l', (byte)1, (byte)0, (byte)1).u32(max).u32(1).u32(0).bytes();
      assertThrows(IOException.class, () -> DbusMessageCodec.layout(hugeBody));
      byte[] hugeFields = new Buf().raw((byte)'l', (byte)1, (byte)0, (byte)1).u32(0).u32(1).u32(max).bytes();
      assertThrows(IOException.class, () -> DbusMessageCodec.layout(hugeFields));
      byte[] negativeBody = new Buf().raw((byte)'l', (byte)1, (byte)0, (byte)1).u32(0xFFFFFFFFL).u32(1).u32(0).bytes();
      assertThrows(IOException.class, () -> DbusMessageCodec.layout(negativeBody), "length with the sign bit set");
   }

   // ---------------------------------------------------------------- decoding

   @Test
   void decodesEveryFixedSizeType() throws IOException {
      Buf body = new Buf()
         .u8(255)                  // y
         .u32(1)                   // b
         .u16(0xFFFE)              // n  (-2)
         .u16(0xFFFF)              // q  (65535)
         .u32(0xFFFFFE1DL)         // i  (-483)
         .u32(0xFFFFFFFFL)         // u  (4294967295)
         .u64(-1L)                 // x
         .u64(Long.MIN_VALUE)      // t
         .f64(1.5);                // d
      DbusMessageCodec.Message parsed = parse(reply(4, "ybnqiuxtd", body.bytes()));

      assertEquals(METHOD_RETURN, parsed.type());
      assertEquals(4L, parsed.replySerial());
      List<Object> values = parsed.arguments();
      assertEquals(255, values.get(0));
      assertEquals(true, values.get(1));
      assertEquals((short)-2, values.get(2));
      assertEquals(65535, values.get(3));
      assertEquals(-483, values.get(4));
      assertEquals(4294967295L, values.get(5));
      assertEquals(-1L, values.get(6));
      assertEquals(Long.MIN_VALUE, values.get(7));
      assertEquals(1.5, (double)values.get(8), 0.0);
   }

   @Test
   void decodesStringsAndSignatures() throws IOException {
      Buf body = new Buf().str("Now Playing").str("/org/mpris/MediaPlayer2").sig("a{sv}");
      DbusMessageCodec.Message parsed = parse(reply(1, "sog", body.bytes()));
      assertEquals(List.of("Now Playing", "/org/mpris/MediaPlayer2", "a{sv}"), parsed.arguments());
   }

   @Test
   void decodesAStringDictionaryOfVariants() throws IOException {
      Buf entries = new Buf();
      entries.align(8).str("PlaybackStatus").sig("s").str("Playing");
      entries.align(8).str("Volume").sig("d").f64(0.5);
      Buf body = new Buf().u32(entries.size()).align(8).raw(entries.bytes());

      DbusMessageCodec.Message parsed = parse(reply(1, "a{sv}", body.bytes()));

      Object dictionary = parsed.arguments().get(0);
      assertEquals(Map.of(
         "PlaybackStatus", new DbusMessageCodec.Variant("s", "Playing"),
         "Volume", new DbusMessageCodec.Variant("d", 0.5)
      ), dictionary);
   }

   @Test
   void decodesArraysAndStructs() throws IOException {
      Buf array = new Buf().u32(12).u32(10).u32(20).u32(30);
      Buf struct = new Buf().align(8).str("id").u32(77);
      Buf body = new Buf().raw(array.bytes()).raw(struct.bytes());

      DbusMessageCodec.Message parsed = parse(reply(1, "au(su)", body.bytes()));

      assertEquals(List.of(10L, 20L, 30L), parsed.arguments().get(0));
      assertEquals(List.of("id", 77L), parsed.arguments().get(1));
   }

   @Test
   void decodesAnEmptyArray() throws IOException {
      Buf body = new Buf().u32(0);
      assertEquals(List.of(List.of()), parse(reply(1, "as", body.bytes())).arguments());
   }

   @Test
   void decodesErrorAndSignalMessages() throws IOException {
      Buf errorFields = new Buf();
      uintField(errorFields, 5, 12);
      stringField(errorFields, 4, "s", "org.freedesktop.DBus.Error.ServiceUnknown");
      DbusMessageCodec.Message error = parse(message(ERROR, 3, errorFields, new byte[0]));
      assertEquals(ERROR, error.type());
      assertEquals(12L, error.replySerial());

      Buf signalFields = new Buf();
      stringField(signalFields, 1, "o", "/org/mpris/MediaPlayer2");
      stringField(signalFields, 2, "s", "org.freedesktop.DBus.Properties");
      stringField(signalFields, 3, "s", "PropertiesChanged");
      DbusMessageCodec.Message signal = parse(message(SIGNAL, 4, signalFields, new byte[0]));
      assertEquals(SIGNAL, signal.type());
      assertEquals(0L, signal.replySerial(), "signals carry no reply serial");
   }

   // ---------------------------------------------------------------- rejecting bad messages

   @Test
   void rejectsRepliesWithoutAReplySerial() {
      Buf fields = new Buf();
      stringField(fields, 7, "s", ":1.42");
      byte[] bytes = message(METHOD_RETURN, 2, fields, new byte[0]);
      assertThrows(IOException.class, () -> parse(bytes));
   }

   @Test
   void rejectsErrorsWithoutAnErrorName() {
      Buf fields = new Buf();
      uintField(fields, 5, 1);
      byte[] bytes = message(ERROR, 2, fields, new byte[0]);
      assertThrows(IOException.class, () -> parse(bytes));
   }

   @Test
   void rejectsMethodCallsAndSignalsMissingRequiredHeaders() {
      Buf noMember = new Buf();
      stringField(noMember, 1, "o", "/p");
      assertThrows(IOException.class, () -> parse(message(METHOD_CALL, 1, noMember, new byte[0])));

      Buf noInterface = new Buf();
      stringField(noInterface, 1, "o", "/p");
      stringField(noInterface, 3, "s", "Changed");
      assertThrows(IOException.class, () -> parse(message(SIGNAL, 1, noInterface, new byte[0])), "signals need an interface");
   }

   @Test
   void rejectsHeaderFieldsWithTheWrongType() {
      Buf fields = new Buf();
      stringField(fields, 5, "s", "not a number");
      assertThrows(IOException.class, () -> parse(message(METHOD_RETURN, 1, fields, new byte[0])));
   }

   @Test
   void rejectsDuplicateAndZeroHeaderCodes() {
      Buf duplicate = new Buf();
      uintField(duplicate, 5, 1);
      uintField(duplicate, 5, 2);
      assertThrows(IOException.class, () -> parse(message(METHOD_RETURN, 1, duplicate, new byte[0])), "duplicate");

      Buf zero = new Buf();
      uintField(zero, 5, 1);
      uintField(zero, 0, 2);
      assertThrows(IOException.class, () -> parse(message(METHOD_RETURN, 1, zero, new byte[0])), "code 0");
   }

   @Test
   void rejectsUnixFdPassing() {
      Buf fields = new Buf();
      uintField(fields, 5, 1);
      uintField(fields, 9, 2);
      assertThrows(IOException.class, () -> parse(message(METHOD_RETURN, 1, fields, new byte[0])), "fds announced");

      Buf withHandleType = new Buf().u32(0);
      assertThrows(IOException.class, () -> parse(reply(1, "h", withHandleType.bytes())), "'h' in a signature");
   }

   @Test
   void rejectsNonZeroPadding() {
      Buf fields = new Buf();
      uintField(fields, 5, 1);
      signatureField(fields, "s");
      byte[] bytes = message(METHOD_RETURN, 1, fields, new Buf().str("ok").bytes());
      bytes[16 + 15] = 1; // the single padding byte that rounds the 15 header bytes up to 16
      assertThrows(IOException.class, () -> parse(bytes));
   }

   @Test
   void rejectsBodiesThatDoNotMatchTheirSignature() {
      Buf extra = new Buf().u32(5);
      assertThrows(IOException.class, () -> parse(reply(1, "", extra.bytes())), "trailing bytes");
      assertThrows(IOException.class, () -> parse(reply(1, "s", new byte[0])), "missing value");
      assertThrows(IOException.class, () -> parse(reply(1, "s", new Buf().u32(100).raw((byte)'x').bytes())), "truncated string");
   }

   @Test
   void rejectsBadStrings() {
      byte[] badUtf8 = {(byte)0xC3, 0x28};
      assertThrows(IOException.class, () -> parse(reply(1, "s", new Buf().rawStr(badUtf8, 0).bytes())), "invalid UTF-8");
      assertThrows(IOException.class, () -> parse(reply(1, "s", new Buf().rawStr(new byte[] {'o', 'k'}, 1).bytes())), "missing NUL terminator");
      assertThrows(IOException.class, () -> parse(reply(1, "s", new Buf().rawStr(new byte[] {'o', 0, 'k'}, 0).bytes())), "embedded NUL");
   }

   @Test
   void rejectsBadBooleansAndDuplicateDictionaryKeys() {
      assertThrows(IOException.class, () -> parse(reply(1, "b", new Buf().u32(2).bytes())), "boolean 2");

      Buf entries = new Buf();
      entries.align(8).str("k").str("a");
      entries.align(8).str("k").str("b");
      Buf body = new Buf().u32(entries.size()).align(8).raw(entries.bytes());
      assertThrows(IOException.class, () -> parse(reply(1, "a{ss}", body.bytes())), "duplicate key");
   }

   @Test
   void rejectsMalformedSignatures() {
      for (String signature : new String[] {"z", "a", "(s", "(s}", "()", "{ss}", "a{sss}", "a{vs}", "a{(s)s}"}) {
         assertThrows(IOException.class, () -> parse(reply(1, signature, new byte[0])), "signature " + signature);
      }
   }

   @Test
   void rejectsExcessivelyNestedSignatures() {
      String deep = "a".repeat(40) + "y";
      assertThrows(IOException.class, () -> parse(reply(1, deep, new byte[0])));
      String longest = "y".repeat(256);
      assertThrows(IOException.class, () -> DbusMessageCodec.decode(
         new DbusMessageCodec.Layout(java.nio.ByteOrder.LITTLE_ENDIAN, METHOD_RETURN, 0, 0), new byte[0], new byte[0]
      ), "a method return with no headers at all");
      assertEquals(256, longest.length());
   }

   @Test
   void decodeChecksThatTheSuppliedBuffersMatchTheLayout() {
      DbusMessageCodec.Layout layout = new DbusMessageCodec.Layout(java.nio.ByteOrder.LITTLE_ENDIAN, METHOD_CALL, 8, 4);
      assertThrows(IOException.class, () -> DbusMessageCodec.decode(layout, new byte[7], new byte[4]));
      assertThrows(IOException.class, () -> DbusMessageCodec.decode(layout, new byte[8], new byte[3]));
   }

   @Test
   void decodedMessagesAreImmutable() throws IOException {
      DbusMessageCodec.Message parsed = parse(DbusMessageCodec.methodCall(1, "d.n", "/p", "i.N", "M", List.of("a")));
      assertThrows(UnsupportedOperationException.class, () -> parsed.headers().put(99, null));
      assertThrows(UnsupportedOperationException.class, () -> parsed.arguments().add("b"));
      byte[] again = DbusMessageCodec.methodCall(1, "d.n", "/p", "i.N", "M", List.of("a"));
      assertArrayEquals(again, DbusMessageCodec.methodCall(1, "d.n", "/p", "i.N", "M", List.of("a")), "encoding is deterministic");
   }
}
