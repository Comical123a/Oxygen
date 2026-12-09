package dev.oxygen.client.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.awt.Color;
import java.util.List;
import org.junit.jupiter.api.Test;

class ColorJsonConverterTest {
   private final ColorJsonConverter converter = new ColorJsonConverter();

   private static JsonElement json(String text) {
      return JsonParser.parseString(text);
   }

   @Test
   void toJsonWritesRedGreenBlueAlphaInOrder() {
      assertEquals(json("[10,20,30,40]"), this.converter.toJson(new Color(10, 20, 30, 40)));
   }

   @Test
   void fromJsonReadsRedGreenBlueAlphaInOrder() {
      assertEquals(new Color(10, 20, 30, 40), this.converter.fromJson(json("[10,20,30,40]")));
   }

   @Test
   void opaqueColorsKeepAFullAlpha() {
      assertEquals(json("[255,128,0,255]"), this.converter.toJson(new Color(255, 128, 0)));
   }

   @Test
   void colorsSurviveARoundTrip() {
      List<Color> colors = List.of(
         new Color(0, 0, 0, 0),
         new Color(255, 255, 255, 255),
         new Color(1, 2, 3, 4),
         new Color(255, 0, 0, 128),
         Color.CYAN,
         new Color(0x80FF8040, true)
      );
      for (Color color : colors) {
         assertEquals(color, this.converter.fromJson(this.converter.toJson(color)), color.toString());
      }
   }

   @Test
   void extraArrayEntriesAreIgnored() {
      assertEquals(new Color(1, 2, 3, 4), this.converter.fromJson(json("[1,2,3,4,5,6]")));
   }

   @Test
   void anArrayWithoutAnAlphaChannelIsRejected() {
      assertThrows(IllegalArgumentException.class, () -> this.converter.fromJson(json("[1,2,3]")));
   }

   @Test
   void anEmptyArrayIsRejected() {
      assertThrows(IllegalArgumentException.class, () -> this.converter.fromJson(new JsonArray()));
   }

   @Test
   void nonArrayJsonIsRejected() {
      assertThrows(IllegalArgumentException.class, () -> this.converter.fromJson(new JsonObject()));
      assertThrows(IllegalArgumentException.class, () -> this.converter.fromJson(new JsonPrimitive(0xFF0000)));
      assertThrows(IllegalArgumentException.class, () -> this.converter.fromJson(new JsonPrimitive("#FF0000")));
      assertThrows(IllegalArgumentException.class, () -> this.converter.fromJson(JsonNull.INSTANCE));
   }

   @Test
   void outOfRangeComponentsAreRejected() {
      assertThrows(IllegalArgumentException.class, () -> this.converter.fromJson(json("[256,0,0,0]")));
      assertThrows(IllegalArgumentException.class, () -> this.converter.fromJson(json("[0,0,0,-1]")));
   }

   @Test
   void nonNumericComponentsAreRejected() {
      assertThrows(IllegalArgumentException.class, () -> this.converter.fromJson(json("[\"red\",0,0,0]")));
   }
}
