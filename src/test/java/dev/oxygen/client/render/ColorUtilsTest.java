package dev.oxygen.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.Color;
import org.junit.jupiter.api.Test;

class ColorUtilsTest {
   @Test
   void parsesThreeSixAndEightDigitHexColors() {
      assertEquals(new Color(0xAA, 0xBB, 0xCC), ColorUtils.parseHexColor("#abc"));
      assertEquals(new Color(0xAA, 0xBB, 0xCC), ColorUtils.parseHexColor("AABBCC"));
      assertEquals(new Color(0xAA, 0xBB, 0xCC, 0x80), ColorUtils.parseHexColor("#80AABBCC"));
      assertEquals(new Color(0x34, 0x56, 0x78, 0x12), ColorUtils.parseHexColor("#12345678"));
   }

   @Test
   void rejectsMalformedHexColors() {
      for (String text : new String[] {"", "#12", "#12345", "#1234567", "#123456789"}) {
         assertThrows(IllegalArgumentException.class, () -> ColorUtils.parseHexColor(text), text);
      }
      assertThrows(IllegalArgumentException.class, () -> ColorUtils.parseHexColor("#GGGGGG"));
   }

   @Test
   void packsAndModulatesArgbChannels() {
      assertEquals(0x78123456, ColorUtils.packArgb(0x12, 0x34, 0x56, 0x78));
      assertEquals(0xFFFFFF00, ColorUtils.packArgb(0x1FF, -1, 0x100, 0x1FF));
      assertEquals(0xBFFF7F3F, ColorUtils.packArgb(1.0F, 0.5F, 0.25F, 0.75F));

      assertEquals(0x12345678, ColorUtils.modulateArgb(0x12345678, 256, 256, 256, 256));
      assertEquals(0x091A2B3C, ColorUtils.modulateArgb(0x12345678, 128, 128, 128, 128));
      assertEquals(0x121A0078, ColorUtils.modulateArgb(0x12345678, new int[] {128, 0, 256, 256}));
      assertEquals(0x12342B00, ColorUtils.modulateRgb(0x12345678, 256, 128, 0));
   }

   @Test
   void convertsBetweenColorsAndArgb() {
      Color color = new Color(1, 2, 3, 4);
      assertEquals(color, ColorUtils.fromArgb(0x04010203));
      assertEquals(0x04010203, ColorUtils.toArgb(color, 4));
      assertEquals(0xFF010203, ColorUtils.toArgb(new Color(1, 2, 3), 1.0F));
      assertEquals(0x7F010203, ColorUtils.toArgb(new Color(1, 2, 3), 0.5F));
   }

   @Test
   void appliesAndClampsAlpha() {
      Color color = new Color(10, 20, 30, 40);
      assertEquals(new Color(10, 20, 30, 128), ColorUtils.withAlpha(color, 128));
      assertEquals(new Color(10, 20, 30, 0), ColorUtils.withAlpha(color, -5));
      assertEquals(new Color(10, 20, 30, 255), ColorUtils.withAlpha(color, 300));
      assertEquals(new Color(10, 20, 30, 128), ColorUtils.withAlpha(color, 0.5F));
      assertEquals(new Color(10, 20, 30, 0), ColorUtils.transparent(color));
      assertEquals(new Color(10, 20, 30, 20), ColorUtils.multiplyAlpha(color, 0.5F));
   }

   @Test
   void formatsHexAndRgbStrings() {
      assertEquals("04010203", ColorUtils.toHex(new Color(1, 2, 3, 4), false));
      assertEquals("#04010203", ColorUtils.toHex(new Color(1, 2, 3, 4), true));
      assertEquals("ffffffff", ColorUtils.toHex(new Color(255, 255, 255, 255), false));
      assertEquals("rgb(1, 2, 3)", ColorUtils.formatRgb(new Color(1, 2, 3, 4), false));
      assertEquals("rgba(1, 2, 3, 4)", ColorUtils.formatRgb(new Color(1, 2, 3, 4), true));
   }

   @Test
   void darkensAndBrightensWithoutChangingAlpha() {
      assertEquals(new Color(50, 25, 12, 200), ColorUtils.darken(new Color(100, 50, 25, 200), 0.5F));
      assertEquals(new Color(0, 0, 0, 200), ColorUtils.darken(new Color(100, 50, 25, 200), 0.0F));
      assertEquals(new Color(20, 40, 60, 40), ColorUtils.brighten(new Color(10, 20, 30, 40), 0.5F));
      assertEquals(new Color(2, 2, 2, 40), ColorUtils.brighten(new Color(0, 0, 0, 40), 0.5F));
      assertEquals(new Color(4, 0, 4, 40), ColorUtils.brighten(new Color(1, 0, 2, 40), 0.5F));
   }

   @Test
   void mapsProgressOntoTheRedGreenGradient() {
      assertColor(255, 0, 0, ColorUtils.redToGreen(0.0F));
      assertColor(255, 128, 0, ColorUtils.redToGreen(0.25F));
      assertColor(255, 255, 0, ColorUtils.redToGreen(0.5F));
      assertColor(0, 255, 0, ColorUtils.redToGreen(1.0F));
   }

   @Test
   void blendsColorsAndAlphaByWeight() {
      assertEquals(Color.RED, ColorUtils.blend(Color.RED, Color.BLUE, 1.0F));
      assertEquals(Color.BLUE, ColorUtils.blend(Color.RED, Color.BLUE, 0.0F));
      assertEquals(new Color(127, 0, 127, 255), ColorUtils.blend(Color.RED, Color.BLUE, 0.5F));
      assertEquals(
         new Color(127, 127, 127, 127),
         ColorUtils.blend(new Color(0, 0, 0, 0), new Color(255, 255, 255, 255), 0.5F)
      );
   }

   private static void assertColor(int red, int green, int blue, Color actual) {
      assertEquals(red, actual.getRed(), "red");
      assertEquals(green, actual.getGreen(), "green");
      assertEquals(blue, actual.getBlue(), "blue");
   }
}
