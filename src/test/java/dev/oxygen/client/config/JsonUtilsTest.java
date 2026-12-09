package dev.oxygen.client.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class JsonUtilsTest {
   private static JsonObject json(String text) {
      return JsonParser.parseString(text).getAsJsonObject();
   }

   // --- isRecursivelyEmpty --------------------------------------------------------------------

   @Test
   void anEmptyObjectIsRecursivelyEmpty() {
      assertTrue(JsonUtils.isRecursivelyEmpty(new JsonObject()));
   }

   @Test
   void objectsContainingOnlyEmptyObjectsAreRecursivelyEmpty() {
      assertTrue(JsonUtils.isRecursivelyEmpty(json("{\"a\":{}}")));
      assertTrue(JsonUtils.isRecursivelyEmpty(json("{\"a\":{\"b\":{\"c\":{}}},\"d\":{}}")));
   }

   @Test
   void anyPrimitiveMakesAnObjectNonEmpty() {
      assertFalse(JsonUtils.isRecursivelyEmpty(json("{\"a\":1}")));
      assertFalse(JsonUtils.isRecursivelyEmpty(json("{\"a\":\"\"}")));
      assertFalse(JsonUtils.isRecursivelyEmpty(json("{\"a\":false}")));
   }

   @Test
   void aDeeplyNestedPrimitiveMakesEveryLevelNonEmpty() {
      assertFalse(JsonUtils.isRecursivelyEmpty(json("{\"a\":{\"b\":{\"c\":1}}}")));
      assertFalse(JsonUtils.isRecursivelyEmpty(json("{\"a\":{},\"b\":{\"c\":{\"d\":true}}}")));
   }

   @Test
   void arraysCountAsContentEvenWhenEmpty() {
      assertFalse(JsonUtils.isRecursivelyEmpty(json("{\"a\":[]}")));
      assertFalse(JsonUtils.isRecursivelyEmpty(json("{\"a\":{\"b\":[]}}")));
   }

   @Test
   void explicitNullsCountAsContent() {
      JsonObject object = new JsonObject();
      object.add("a", JsonNull.INSTANCE);
      assertFalse(JsonUtils.isRecursivelyEmpty(object));
   }

   @Test
   void aSingleNonEmptySiblingDecidesTheResult() {
      assertFalse(JsonUtils.isRecursivelyEmpty(json("{\"empty\":{},\"full\":{\"x\":1}}")));
   }

   // --- hasProperties -------------------------------------------------------------------------

   @Test
   void hasPropertiesIsTrueWhenEveryNameIsPresent() {
      JsonObject object = json("{\"a\":1,\"b\":2,\"c\":3}");
      assertTrue(JsonUtils.hasProperties(object, "a"));
      assertTrue(JsonUtils.hasProperties(object, "a", "b", "c"));
   }

   @Test
   void hasPropertiesIsFalseWhenAnyNameIsMissing() {
      JsonObject object = json("{\"a\":1,\"b\":2}");
      assertFalse(JsonUtils.hasProperties(object, "a", "z"));
      assertFalse(JsonUtils.hasProperties(object, "z"));
   }

   @Test
   void aKeyWithANullValueStillCountsAsPresent() {
      JsonObject object = new JsonObject();
      object.add("a", JsonNull.INSTANCE);
      assertTrue(JsonUtils.hasProperties(object, "a"));
   }

   @Test
   void askingForNoPropertiesIsTriviallyTrue() {
      assertTrue(JsonUtils.hasProperties(new JsonObject()));
      assertTrue(JsonUtils.hasProperties(json("{\"a\":1}")));
   }

   @Test
   void hasPropertiesIsCaseSensitive() {
      assertFalse(JsonUtils.hasProperties(json("{\"Name\":1}"), "name"));
   }

   // --- removeProperties ----------------------------------------------------------------------

   @Test
   void removePropertiesDeletesTheNamedKeys() {
      JsonObject object = json("{\"a\":1,\"b\":2,\"c\":3}");
      JsonUtils.removeProperties(object, "a", "c");
      assertEquals(json("{\"b\":2}"), object);
   }

   @Test
   void removingMissingKeysIsHarmless() {
      JsonObject object = json("{\"a\":1}");
      assertDoesNotThrow(() -> JsonUtils.removeProperties(object, "nope", "also-nope"));
      assertEquals(json("{\"a\":1}"), object);
   }

   @Test
   void removingNothingLeavesTheObjectAlone() {
      JsonObject object = json("{\"a\":1}");
      JsonUtils.removeProperties(object);
      assertEquals(json("{\"a\":1}"), object);
   }

   @Test
   void removePropertiesOnlyTouchesTopLevelKeys() {
      JsonObject object = json("{\"a\":{\"b\":1},\"b\":2}");
      JsonUtils.removeProperties(object, "b");
      assertEquals(json("{\"a\":{\"b\":1}}"), object);
   }

   @Test
   void removingEveryKeyLeavesARecursivelyEmptyObject() {
      JsonObject object = json("{\"a\":1,\"b\":{\"c\":2}}");
      JsonUtils.removeProperties(object, "a", "b");
      assertTrue(JsonUtils.isRecursivelyEmpty(object));
   }

   @Test
   void arraysAreNotConsideredByHasProperties() {
      JsonObject object = new JsonObject();
      object.add("list", new JsonArray());
      assertTrue(JsonUtils.hasProperties(object, "list"));
   }
}
