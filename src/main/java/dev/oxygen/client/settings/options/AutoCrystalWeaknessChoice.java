package dev.oxygen.client.settings.options;

import dev.oxygen.client.settings.NamedEntry;

public enum AutoCrystalWeaknessChoice implements NamedEntry {
   NONE("None"),
   NORMAL("Normal"),
   SILENT("Silent");

   private final String displayName;

   @Override
   public String getName() {
      return this.displayName;
   }

   AutoCrystalWeaknessChoice(String displayName) {
      this.displayName = displayName;
   }
}
