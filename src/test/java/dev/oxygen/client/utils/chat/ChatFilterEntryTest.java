package dev.oxygen.client.utils.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ChatFilterEntryTest {
   @Test
   void accessorsReturnTheComponents() {
      ChatFilterEntry entry = new ChatFilterEntry("spam", "buy now");
      assertEquals("spam", entry.id());
      assertEquals("buy now", entry.filter());
   }

   @Test
   void entriesWithTheSameIdAndFilterAreEqual() {
      assertEquals(new ChatFilterEntry("a", "b"), new ChatFilterEntry("a", "b"));
      assertEquals(new ChatFilterEntry("a", "b").hashCode(), new ChatFilterEntry("a", "b").hashCode());
   }

   @Test
   void entriesDifferByIdOrFilter() {
      assertNotEquals(new ChatFilterEntry("a", "b"), new ChatFilterEntry("x", "b"));
      assertNotEquals(new ChatFilterEntry("a", "b"), new ChatFilterEntry("a", "x"));
   }

   @Test
   void componentsMayBeNull() {
      ChatFilterEntry entry = new ChatFilterEntry(null, null);
      assertNull(entry.id());
      assertNull(entry.filter());
      assertEquals(entry, new ChatFilterEntry(null, null));
   }

   @Test
   void toStringNamesTheRecordAndComponents() {
      assertEquals("ChatFilterEntry[id=a, filter=b]", new ChatFilterEntry("a", "b").toString());
   }
}
