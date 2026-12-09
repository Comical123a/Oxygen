package dev.oxygen.client.modules.misc;

import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.settings.BooleanSetting;
import dev.oxygen.client.settings.Setting;
import org.slf4j.Logger;

public class NoPacketKickModule extends Module {
   public final Setting<Boolean> messageSetting;

   public NoPacketKickModule() {
      super("NoPacketKick", "Cancels broken packets that may cause you getting kicked.", ModuleCategory.MISC, new String[0]);
      this.messageSetting = this.add(new BooleanSetting("Message", false));
      this.setDrawn(false);
   }

   public void logInterceptedException(Throwable exception) {
      if (this.messageSetting.getValue()) {
         try {
            Logger logger = dev.oxygen.client.ClientAccess.logger;
            String message = exception.getLocalizedMessage();
            logger.warn("Intercepted exception: {}", message);
         } catch (Throwable ignored) {
         }
      }
   }
}
