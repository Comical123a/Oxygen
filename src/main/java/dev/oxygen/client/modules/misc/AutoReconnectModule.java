package dev.oxygen.client.modules.misc;

import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.settings.NumberSetting;
import dev.oxygen.client.settings.Setting;

public class AutoReconnectModule extends Module {
   public final Setting<Integer> minutesSetting;
   public final Setting<Float> secondsSetting;

   public AutoReconnectModule() {
      super("AutoReconnect", "Reconnects to the server automatically if you get kicked.", ModuleCategory.MISC, new String[0]);
      this.minutesSetting = this.add(new NumberSetting<>("Minutes", 0, 0, 15).withUnit("m"));
      this.secondsSetting = this.add(new NumberSetting<>("Seconds", 5.0F, 0.0F, 59.0F).withUnit("s"));
      this.secondsSetting.setConfigName("Delay");
      this.setDrawn(false);
   }
}
