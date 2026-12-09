package dev.oxygen.client.modules.misc;

import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;

public class NoNarratorModule extends Module {
   public NoNarratorModule() {
      super("NoNarrator", "Disables the narrator feature.", ModuleCategory.MISC, new String[0]);
      this.setDrawn(false);
   }
}
