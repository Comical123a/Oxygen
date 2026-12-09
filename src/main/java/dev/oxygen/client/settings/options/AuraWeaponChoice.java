package dev.oxygen.client.settings.options;

import dev.oxygen.client.settings.NamedEntry;

public enum AuraWeaponChoice implements NamedEntry {
   NONE("None"),
   REQUIRE("Require"),
   SWAP("Swap");

   private final String displayName;

   @Override
   public String getName() {
      return this.displayName;
   }

   AuraWeaponChoice(String displayName) {
      this.displayName = displayName;
   }
}
