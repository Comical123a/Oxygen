package dev.oxygen.client.gui;

import dev.oxygen.client.settings.NamedEntry;

public enum ClickGuiStyle implements NamedEntry {
   DEFAULT("Default"),
   METEOR("Meteor"),
   CUSTOM("Custom");

   private final String displayName;

   @Override
   public String getName() {
      return this.displayName;
   }

   ClickGuiStyle(String displayName) {
      this.displayName = displayName;
   }
}
