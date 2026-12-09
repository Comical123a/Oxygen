package dev.oxygen.client.modules.misc;

import dev.oxygen.client.modules.Keybind;
import dev.oxygen.client.settings.options.MacroType;

public class HoldMacro extends Macro {
   private boolean pressed;

   public HoldMacro(String name, Keybind keybind) {
      super(name, MacroType.HOLD, keybind);
   }

   @Override
   public void run() {
   }

   public void updatePressed(boolean pressed) {
      if (this.pressed == pressed) {
         return;
      }
      this.pressed = pressed;
      if (this.commands.isEmpty()) {
         return;
      }
      if (this.pressed) {
         String command = (String)this.commands.getFirst();
         Macro.executeCommands(command);
      } else {
         String command = (String)this.commands.getLast();
         Macro.executeCommands(command);
      }
   }

}
