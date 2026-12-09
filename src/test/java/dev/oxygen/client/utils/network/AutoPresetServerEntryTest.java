package dev.oxygen.client.utils.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

@SuppressWarnings({"rawtypes", "unchecked"})
class AutoPresetServerEntryTest {
   @Test
   void anEntryRemembersItsServer() {
      assertEquals("play.example.com", new AutoPresetServerEntry("play.example.com").getServer());
   }

   @Test
   void aNewEntryHasNoKitAndNoPresets() {
      AutoPresetServerEntry entry = new AutoPresetServerEntry("play.example.com");
      assertFalse(entry.hasKit());
      assertNull(entry.getKitName());
      assertTrue(entry.getPresets().isEmpty());
   }

   @Test
   void settingAKitNameMakesTheEntryHaveAKit() {
      AutoPresetServerEntry entry = new AutoPresetServerEntry("play.example.com");
      entry.setKitName("pvp");
      assertTrue(entry.hasKit());
      assertEquals("pvp", entry.getKitName());
   }

   @Test
   void theKitCanBeClearedAgain() {
      AutoPresetServerEntry entry = new AutoPresetServerEntry("play.example.com");
      entry.setKitName("pvp");
      entry.setKitName(null);
      assertFalse(entry.hasKit());
   }

   @Test
   void anEmptyKitNameStillCountsAsAKit() {
      AutoPresetServerEntry entry = new AutoPresetServerEntry("play.example.com");
      entry.setKitName("");
      assertTrue(entry.hasKit());
   }

   @Test
   void thePresetMapIsLiveAndSharedBetweenCalls() {
      AutoPresetServerEntry entry = new AutoPresetServerEntry("play.example.com");
      entry.getPresets().put("helmet", "preset-1");
      assertSame(entry.getPresets(), entry.getPresets());
      assertEquals("preset-1", entry.getPresets().get("helmet"));
   }

   @Test
   void presetsOfDifferentEntriesAreIndependent() {
      AutoPresetServerEntry first = new AutoPresetServerEntry("a");
      AutoPresetServerEntry second = new AutoPresetServerEntry("b");
      first.getPresets().put("k", "v");
      assertTrue(second.getPresets().isEmpty());
   }
}
