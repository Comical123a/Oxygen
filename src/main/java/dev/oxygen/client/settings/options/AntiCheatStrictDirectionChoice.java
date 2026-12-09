package dev.oxygen.client.settings.options;

import dev.oxygen.client.settings.NamedEntry;

public enum AntiCheatStrictDirectionChoice implements NamedEntry {
   OFF("Off"),
   NCP("NCP"),
   GRIM("Grim");

   private final String displayName;

   @Override
   public String getName() {
      return this.displayName;
   }

   AntiCheatStrictDirectionChoice(String displayName) {
      this.displayName = displayName;
   }
}
