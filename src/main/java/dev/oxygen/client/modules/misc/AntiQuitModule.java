package dev.oxygen.client.modules.misc;

import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.settings.BooleanSetting;
import dev.oxygen.client.settings.Setting;

public class AntiQuitModule extends Module {
   public final Setting<Boolean> disconnectSetting;
   public final Setting<Boolean> gameCloseSetting;

   public AntiQuitModule() {
      super("AntiQuit", "Prevents you from quitting the game/server accidentally.", ModuleCategory.MISC, new String[]{"antidisconnect"});
      this.disconnectSetting = this.add(new BooleanSetting("Disconnect", false));
      this.gameCloseSetting = this.add(new BooleanSetting("GameClose", false));
   }
}
