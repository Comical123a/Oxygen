package dev.oxygen.client.events;

import dev.oxygen.client.modules.misc.Macro;

public final class MacroTriggerEvent extends CancellableEvent {
   private final Macro macro;

   public MacroTriggerEvent(Macro macro) {
      this.macro = macro;
   }

   public Macro getMacro() {
      return this.macro;
   }
}
