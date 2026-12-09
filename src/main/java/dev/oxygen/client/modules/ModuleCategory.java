package dev.oxygen.client.modules;

import dev.oxygen.client.settings.NamedEntry;

public enum ModuleCategory implements NamedEntry {
   COMBAT("Combat"),
   MISC("Misc"),
   RENDER("Render"),
   MOVEMENT("Movement"),
   PLAYER("Player"),
   EXPLOIT("Exploit"),
   CLIENT("Client"),
   HUD("HUD");

   private final String displayName;

   @Override
   public String getName() {
      return this.displayName;
   }

   ModuleCategory(String displayName) {
      this.displayName = displayName;
   }

}
