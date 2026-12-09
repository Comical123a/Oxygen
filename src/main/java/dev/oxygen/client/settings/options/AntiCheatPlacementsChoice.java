package dev.oxygen.client.settings.options;

import dev.oxygen.client.settings.NamedEntry;

public enum AntiCheatPlacementsChoice implements NamedEntry {
   VANILLA("Vanilla"),
   PAPER("Paper");

   private final String displayName;

   @Override
   public String getName() {
      return this.displayName;
   }

   AntiCheatPlacementsChoice(String displayName) {
      this.displayName = displayName;
   }
}
