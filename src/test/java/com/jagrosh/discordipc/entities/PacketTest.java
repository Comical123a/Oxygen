package com.jagrosh.discordipc.entities;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class PacketTest {
   private static JsonObject json(String key, String value) {
      JsonObject object = new JsonObject();
      object.addProperty(key, value);
      return object;
   }

   private static ByteBuffer littleEndian(byte[] bytes) {
      return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
   }

   @Test
   void opCodesAreNumberedInProtocolOrder() {
      // The opcode sent on the wire is the enum ordinal, so this order is part of the Discord IPC protocol.
      assertEquals(0, Packet.OpCode.HANDSHAKE.ordinal());
      assertEquals(1, Packet.OpCode.FRAME.ordinal());
      assertEquals(2, Packet.OpCode.CLOSE.ordinal());
      assertEquals(3, Packet.OpCode.PING.ordinal());
      assertEquals(4, Packet.OpCode.PONG.ordinal());
      assertEquals(5, Packet.OpCode.values().length);
   }

   @Test
   void headerStartsWithALittleEndianOpcodeAndBodyLength() {
      JsonObject payload = json("cmd", "SET_ACTIVITY");
      byte[] bytes = new Packet(Packet.OpCode.FRAME, payload, "UTF-8").toBytes();
      ByteBuffer buffer = littleEndian(bytes);
      assertEquals(1, buffer.getInt(0));
      assertEquals(payload.toString().length(), buffer.getInt(4));
   }

   @Test
   void bodyIsTheJsonEncodedAsUtf8() {
      JsonObject payload = json("cmd", "SET_ACTIVITY");
      byte[] bytes = new Packet(Packet.OpCode.FRAME, payload, "UTF-8").toBytes();
      byte[] body = new byte[bytes.length - 8];
      System.arraycopy(bytes, 8, body, 0, body.length);
      assertArrayEquals(payload.toString().getBytes(StandardCharsets.UTF_8), body);
   }

   @Test
   void totalSizeIsEightHeaderBytesPlusTheBody() {
      JsonObject payload = json("a", "b");
      byte[] bytes = new Packet(Packet.OpCode.PING, payload, "UTF-8").toBytes();
      assertEquals(8 + payload.toString().getBytes(StandardCharsets.UTF_8).length, bytes.length);
   }

   @Test
   void lengthCountsEncodedBytesNotCharacters() {
      JsonObject payload = json("name", "世界é");
      String text = payload.toString();
      byte[] bytes = new Packet(Packet.OpCode.FRAME, payload, "UTF-8").toBytes();
      int byteLength = text.getBytes(StandardCharsets.UTF_8).length;
      assertEquals(byteLength, littleEndian(bytes).getInt(4));
      assertTrue(byteLength > text.length(), "the sample must contain multi-byte characters");
      assertEquals(8 + byteLength, bytes.length);
   }

   @Test
   void everyOpcodeIsWrittenAsItsOrdinal() {
      for (Packet.OpCode opcode : Packet.OpCode.values()) {
         byte[] bytes = new Packet(opcode, new JsonObject(), "UTF-8").toBytes();
         assertEquals(opcode.ordinal(), littleEndian(bytes).getInt(0), opcode.name());
      }
   }

   @Test
   void anEmptyObjectEncodesAsTwoBraces() {
      byte[] bytes = new Packet(Packet.OpCode.CLOSE, new JsonObject(), "UTF-8").toBytes();
      assertEquals(2, littleEndian(bytes).getInt(4));
      assertEquals("{}", new String(bytes, 8, 2, StandardCharsets.UTF_8));
   }

   @Test
   void theConfiguredEncodingControlsTheBodyAndLength() {
      JsonObject payload = json("k", "v");
      byte[] expectedBody = payload.toString().getBytes(StandardCharsets.UTF_16BE);
      byte[] bytes = new Packet(Packet.OpCode.FRAME, payload, "UTF-16BE").toBytes();
      assertEquals(expectedBody.length, littleEndian(bytes).getInt(4));
      byte[] body = new byte[expectedBody.length];
      System.arraycopy(bytes, 8, body, 0, body.length);
      assertArrayEquals(expectedBody, body);
   }

   @Test
   void anUnknownEncodingFallsBackToTheDefaultCharset() {
      JsonObject payload = json("k", "v");
      byte[] bytes = new Packet(Packet.OpCode.FRAME, payload, "definitely-not-a-charset").toBytes();
      byte[] expectedBody = payload.toString().getBytes();
      assertEquals(expectedBody.length, littleEndian(bytes).getInt(4));
      assertEquals(8 + expectedBody.length, bytes.length);
   }

   @Test
   @SuppressWarnings("deprecation")
   void theDeprecatedConstructorDefaultsToUtf8() {
      JsonObject payload = json("name", "é");
      byte[] legacy = new Packet(Packet.OpCode.FRAME, payload).toBytes();
      byte[] explicit = new Packet(Packet.OpCode.FRAME, payload, "UTF-8").toBytes();
      assertArrayEquals(explicit, legacy);
   }

   @Test
   void gettersReturnWhatTheConstructorWasGiven() {
      JsonObject payload = json("a", "b");
      Packet packet = new Packet(Packet.OpCode.PONG, payload, "UTF-8");
      assertEquals(Packet.OpCode.PONG, packet.getOp());
      assertSame(payload, packet.getJson());
   }

   @Test
   void toStringShowsTheOpcodeAndJson() {
      Packet packet = new Packet(Packet.OpCode.FRAME, json("a", "b"), "UTF-8");
      assertEquals("Pkt:FRAME{\"a\":\"b\"}", packet.toString());
   }

   @Test
   void toDecodedStringShowsTheOpcodeAndJson() {
      Packet packet = new Packet(Packet.OpCode.HANDSHAKE, json("v", "1"), "UTF-8");
      assertEquals("Pkt:HANDSHAKE{\"v\":\"1\"}", packet.toDecodedString());
   }

   @Test
   void toDecodedStringFallsBackToTheJsonForAnUnknownEncoding() {
      Packet packet = new Packet(Packet.OpCode.FRAME, json("a", "b"), "definitely-not-a-charset");
      assertEquals("Pkt:FRAME{\"a\":\"b\"}", packet.toDecodedString());
   }
}
