package dev.oxygen.client.render;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TextUtilsTest {
   @Test
   void normalizesCyrillicKeyboardLayout() {
      assertEquals("ghbdtn", TextUtils.normalizeKeyboardLayout("привет"));
      assertEquals("GHBDTN", TextUtils.normalizeKeyboardLayout("ПРИВЕТ"));
      assertEquals("`~", TextUtils.normalizeKeyboardLayout("ёЁ"));
      assertEquals("ghbdtn 123", TextUtils.normalizeKeyboardLayout("привет 123"));
   }

   @Test
   void leavesLatinAndUnknownTextAlone() {
      assertNull(TextUtils.normalizeKeyboardLayout(null));
      assertEquals("", TextUtils.normalizeKeyboardLayout(""));
      assertEquals("qwerty", TextUtils.normalizeKeyboardLayout("qwerty"));
      assertEquals("hello!", TextUtils.normalizeKeyboardLayout("hello!"));
   }

   @Test
   void splitsOnNewlinesAndKeepsEmptySegments() {
      assertArrayEquals(new String[] {"a", "b"}, TextUtils.splitOnDelimiter("a\nb"));
      assertArrayEquals(new String[] {"a", ""}, TextUtils.splitOnDelimiter("a\n"));
      assertArrayEquals(new String[] {"", ""}, TextUtils.splitOnDelimiter("\n"));
      assertArrayEquals(new String[] {"a", "", "b"}, TextUtils.splitOnDelimiter("a\n\nb"));
      assertArrayEquals(new String[] {""}, TextUtils.splitOnDelimiter(""));
   }

   @Test
   void findsTheLastFormattingCode() {
      assertEquals(Character.valueOf(' '), TextUtils.getLastFormattingCode("plain"));
      assertEquals(Character.valueOf('a'), TextUtils.getLastFormattingCode("\u00A7a"));
      assertEquals(Character.valueOf('b'), TextUtils.getLastFormattingCode("\u00A7a\u00A7b"));
      assertEquals(Character.valueOf('l'), TextUtils.getLastFormattingCode("\u00A7a\u00A7l"));
      assertEquals(Character.valueOf('a'), TextUtils.getLastFormattingCode("\u00A7a\u00A7"));
      assertEquals(Character.valueOf(' '), TextUtils.getLastFormattingCode("\u00A7"));
   }

   @Test
   void caseInsensitiveContainsUsesRootLocale() {
      assertTrue(TextUtils.containsIgnoreCase("Hello World", "hello"));
      assertTrue(TextUtils.containsIgnoreCase("Hello World", "WORLD"));
      assertTrue(TextUtils.containsIgnoreCase("Привет", "ПРИВЕТ"));
      assertTrue(TextUtils.containsIgnoreCase("abc", ""));
      assertFalse(TextUtils.containsIgnoreCase("abc", "abcd"));
   }

   @Test
   void splitQuotedArgumentsHandlesQuotesAndWhitespace() {
      assertArrayEquals(new String[] {"hello", "world"}, TextUtils.splitQuotedArguments("hello world"));
      assertArrayEquals(new String[] {"hello world"}, TextUtils.splitQuotedArguments("\"hello world\""));
      assertArrayEquals(new String[] {"a", "b c", "d"}, TextUtils.splitQuotedArguments("a \"b c\" d"));
      assertArrayEquals(new String[] {"a", "b"}, TextUtils.splitQuotedArguments("  a   b  "));
      assertArrayEquals(new String[] {"a", "b"}, TextUtils.splitQuotedArguments("a\tb"));
   }

   @Test
   void splitQuotedArgumentsDropsEmptyQuotedArguments() {
      assertArrayEquals(new String[0], TextUtils.splitQuotedArguments(""));
      assertArrayEquals(new String[0], TextUtils.splitQuotedArguments("   "));
      assertArrayEquals(new String[0], TextUtils.splitQuotedArguments("\"\""));
      assertArrayEquals(new String[] {"a", "b"}, TextUtils.splitQuotedArguments("a \"\" b"));
   }

   @Test
   void splitQuotedArgumentsCharacterizesUnbalancedAndEmbeddedQuotes() {
      assertArrayEquals(new String[] {"unterminated rest"}, TextUtils.splitQuotedArguments("\"unterminated rest"));
      assertArrayEquals(new String[] {"ab cd"}, TextUtils.splitQuotedArguments("a\"b c\"d"));
      assertArrayEquals(new String[] {"ab"}, TextUtils.splitQuotedArguments("\"a\"\"b\""));
   }
}
