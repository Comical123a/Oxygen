package dev.oxygen.client.render.text;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ReverseStringFormatterTest {
   private static final String P = "\u0001";

   @Test
   void lastPrependedArgumentFillsTheFirstPlaceholder() {
      String result = new ReverseStringFormatter().prepend(1).prepend(2).format("a" + P + " b" + P);
      assertEquals("a2 b1", result);
   }

   @Test
   void formatsEveryPrimitiveAndObjectType() {
      String result = new ReverseStringFormatter()
         .prepend(true).prepend(1.5F).prepend('c').prepend((short)7).prepend(42).prepend(9_000_000_000L).prepend("text")
         .format(P + "|" + P + "|" + P + "|" + P + "|" + P + "|" + P + "|" + P);
      assertEquals("text|9000000000|42|7|c|1.5|true", result);
   }

   @Test
   void nullObjectsPrintAsNull() {
      assertEquals("null", new ReverseStringFormatter().prepend((Object)null).format(P));
   }

   @Test
   void templateWithoutPlaceholdersIsReturnedUnchanged() {
      assertEquals("plain", new ReverseStringFormatter().prepend(1).format("plain"));
   }

   @Test
   void missingArgumentsLeaveRemainingPlaceholdersInPlace() {
      assertEquals("1 " + P, new ReverseStringFormatter().prepend(1).format(P + " " + P));
      assertEquals(P, new ReverseStringFormatter().format(P));
   }

   @Test
   void extraArgumentsAreIgnored() {
      assertEquals("x", new ReverseStringFormatter().prepend("y").prepend("x").format(P));
   }

   @Test
   void aFormatterCanBeReusedWithDifferentTemplates() {
      ReverseStringFormatter formatter = new ReverseStringFormatter().prepend("b").prepend("a");
      assertEquals("a-b", formatter.format(P + "-" + P));
      assertEquals("[a][b]", formatter.format("[" + P + "][" + P + "]"));
   }

   @Test
   void characterization_substitutedTextIsScannedForPlaceholdersAgain() {
      // After an argument is inserted the search restarts from the beginning, so an
      // argument that itself contains the placeholder character consumes the next one.
      String result = new ReverseStringFormatter().prepend("B").prepend("A" + P).format(P);
      assertEquals("AB", result);
   }
}
