package dev.oxygen.client.utils.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import java.util.List;
import org.junit.jupiter.api.Test;

class TradeEnchantmentEntryTest {
   private final Gson gson = new Gson();

   @Test
   void accessorsReturnTheConstructorArguments() {
      TradeEnchantmentEntry entry = new TradeEnchantmentEntry("minecraft:sharpness", 5);
      assertEquals("minecraft:sharpness", entry.name());
      assertEquals(5, entry.level());
   }

   @Test
   void theGetterStyleAccessorsAgreeWithTheRecordStyleOnes() {
      TradeEnchantmentEntry entry = new TradeEnchantmentEntry("minecraft:mending", 1);
      assertEquals(entry.name(), entry.getName());
      assertEquals(entry.level(), entry.getLevel());
   }

   @Test
   void entriesWithTheSameNameAndLevelAreEqual() {
      TradeEnchantmentEntry first = new TradeEnchantmentEntry("minecraft:unbreaking", 3);
      TradeEnchantmentEntry second = new TradeEnchantmentEntry("minecraft:unbreaking", 3);
      assertEquals(first, second);
      assertEquals(first.hashCode(), second.hashCode());
   }

   @Test
   void aDifferentNameOrLevelMakesEntriesDiffer() {
      TradeEnchantmentEntry entry = new TradeEnchantmentEntry("minecraft:unbreaking", 3);
      assertNotEquals(entry, new TradeEnchantmentEntry("minecraft:mending", 3));
      assertNotEquals(entry, new TradeEnchantmentEntry("minecraft:unbreaking", 2));
   }

   @Test
   void aNullNameIsSupportedByEqualsAndHashCode() {
      TradeEnchantmentEntry first = new TradeEnchantmentEntry(null, 1);
      TradeEnchantmentEntry second = new TradeEnchantmentEntry(null, 1);
      assertEquals(first, second);
      assertEquals(first.hashCode(), second.hashCode());
      assertNotEquals(first, new TradeEnchantmentEntry("x", 1));
      assertNotEquals(new TradeEnchantmentEntry("x", 1), first);
   }

   @Test
   void anEntryIsNeverEqualToNullOrAnotherType() {
      TradeEnchantmentEntry entry = new TradeEnchantmentEntry("a", 1);
      assertFalse(entry.equals(null));
      assertFalse(entry.equals("a"));
      assertTrue(entry.equals(entry));
   }

   @Test
   void toStringListsTheNameAndLevel() {
      assertEquals("TradeEnchantmentEntry[name=minecraft:sharpness, level=5]",
         new TradeEnchantmentEntry("minecraft:sharpness", 5).toString());
   }

   @Test
   void gsonWritesTheShortSerializedNames() {
      String json = this.gson.toJson(new TradeEnchantmentEntry("minecraft:sharpness", 5));
      assertEquals(JsonParser.parseString("{\"name\":\"minecraft:sharpness\",\"lvl\":5}"), JsonParser.parseString(json));
   }

   @Test
   void gsonReadsTheShortSerializedNames() {
      TradeEnchantmentEntry entry = this.gson.fromJson("{\"name\":\"minecraft:mending\",\"lvl\":1}", TradeEnchantmentEntry.class);
      assertEquals(new TradeEnchantmentEntry("minecraft:mending", 1), entry);
   }

   @Test
   void gsonRoundTripsAList() {
      List<TradeEnchantmentEntry> entries = List.of(
         new TradeEnchantmentEntry("minecraft:sharpness", 5),
         new TradeEnchantmentEntry("minecraft:looting", 3)
      );
      List<TradeEnchantmentEntry> copy = this.gson.fromJson(
         this.gson.toJson(entries), new TypeToken<List<TradeEnchantmentEntry>>() { }.getType());
      assertEquals(entries, copy);
   }

   @Test
   void missingJsonFieldsFallBackToNullAndZero() {
      TradeEnchantmentEntry entry = this.gson.fromJson("{}", TradeEnchantmentEntry.class);
      assertNull(entry.name());
      assertEquals(0, entry.level());
   }

   @Test
   void theJavaFieldNameLevelIsNotAcceptedInJson() {
      TradeEnchantmentEntry entry = this.gson.fromJson("{\"name\":\"a\",\"level\":9}", TradeEnchantmentEntry.class);
      assertEquals(0, entry.level());
   }
}
