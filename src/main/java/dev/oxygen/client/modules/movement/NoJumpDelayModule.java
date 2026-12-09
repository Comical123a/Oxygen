package dev.oxygen.client.modules.movement;

import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;

public class NoJumpDelayModule extends Module {
   public NoJumpDelayModule() {
      super("NoJumpDelay", "Removes the jumping delay when sprint-jumping.", ModuleCategory.MOVEMENT, new String[0]);
      this.setDrawn(false);
   }
}
