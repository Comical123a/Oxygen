package dev.oxygen.client.settings.options;

import dev.oxygen.client.modules.Keybind;
import dev.oxygen.client.modules.misc.Macro;
import dev.oxygen.client.utils.ElapsedTimer;
import java.util.Iterator;

public class DoubleTapMacro extends Macro {
   private final ElapsedTimer tapTimer = new ElapsedTimer();

   public DoubleTapMacro(String name, Keybind keybind) {
      super(name, MacroType.DOUBLE_TAP, keybind);
   }

   @Override
   public void run() {
      if (this.tapTimer.hasElapsed(300L)) {
         this.tapTimer.reset();
      } else {
         Iterator commands = this.commands.iterator();
         while (commands.hasNext()) {
            String command = (String)commands.next();
            Macro.executeCommands(command);
         }
         this.tapTimer.clear();
      }
   }

}
