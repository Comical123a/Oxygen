package dev.oxygen.client.settings.options;

import dev.oxygen.client.settings.NamedEntry;

public enum ChestStealerLookForChoice implements NamedEntry {
   NAME("Name"),
   ITEM("Item");

   private final String displayName;

   @Override
   public String getName() {
      return this.displayName;
   }

   ChestStealerLookForChoice(String displayName) {
      this.displayName = displayName;
   }
}
