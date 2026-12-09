package dev.oxygen.client.settings.options;

import dev.oxygen.client.settings.NamedEntry;

public enum NoSlowStrictInventoryChoice implements NamedEntry {
   NONE("None"),
   NCP("NCP"),
   GRIM_STRICT("GrimStrict");

   private final String displayName;

   @Override
   public String getName() {
      return this.displayName;
   }

   NoSlowStrictInventoryChoice(String displayName) {
      this.displayName = displayName;
   }
}
