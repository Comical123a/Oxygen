package dev.oxygen.client.settings.options;

import dev.oxygen.client.settings.NamedEntry;

public enum ChestStealerModeChoice implements NamedEntry {
   STEAL("Steal"),
   FILL("Fill"),
   DROP("Drop"),
   REFILL("Refill"),
   REKIT("Rekit");

   private final String displayName;

   @Override
   public String getName() {
      return this.displayName;
   }

   ChestStealerModeChoice(String displayName) {
      this.displayName = displayName;
   }
}
