package dev.oxygen.client.settings.options;

import dev.oxygen.client.settings.NamedEntry;

public enum AutoCrystalSilentChoice implements NamedEntry {
   NORMAL("Normal"),
   ALTERNATIVE("Alternative");

   private final String displayName;

   @Override
   public String getName() {
      return this.displayName;
   }

   AutoCrystalSilentChoice(String displayName) {
      this.displayName = displayName;
   }
}
