package dev.oxygen.client.modules.combat;

import com.mojang.blaze3d.platform.InputConstants;


import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.events.WorldRenderEvent;
import dev.oxygen.client.events.EventHandler;
import dev.oxygen.client.utils.ElapsedTimer;
import dev.oxygen.client.settings.SettingLabelCondition;
import dev.oxygen.client.managers.ModuleRegistry;
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.modules.exploit.MultiTaskModule;
import dev.oxygen.client.settings.BooleanSetting;
import dev.oxygen.client.settings.EnumSetting;
import dev.oxygen.client.settings.NamedEntry;
import dev.oxygen.client.settings.NumberSetting;
import dev.oxygen.client.settings.Setting;
import dev.oxygen.client.utils.math.MathUtils;

import com.mojang.blaze3d.platform.InputConstants.Key;
import dev.oxygen.mixin.MinecraftAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class AutoClickerModule extends Module {
   private static MultiTaskModule multiTaskModule;
   private final Setting<ModeChoice> modeSetting;
   private final Setting<Float> cpsSetting;
   private final Setting<Float> delaySetting;
   private final Setting<Boolean> friendProtectSetting;
   private final ElapsedTimer clickTimer;
   private float delayMultiplier;
   private final List<Long> recentClickTimes;

   static {
      multiTaskModule = (MultiTaskModule)ClientContext.getModule(MultiTaskModule.class);
   }

   @Override
   public String getInfo() {
      int recentClickCount = this.recentClickTimes.size();
      return String.valueOf(recentClickCount);
   }

   @EventHandler
   private void onWorldRender(WorldRenderEvent.BeforeBufferSource event) {
      this.recentClickTimes.removeIf(timestamp -> System.currentTimeMillis() - timestamp >= 1000L);

      float clicksPerSecond = this.cpsSetting.getValue();
      long clickIntervalMillis = (long)(1000.0F / clicksPerSecond);

      if (!this.delaySetting.isAtMinimum()) {

         clickIntervalMillis *= (long)this.delayMultiplier;
      }

      if (this.clickTimer.hasElapsed(clickIntervalMillis)) {
         this.performClick();
         this.recentClickTimes.add(System.currentTimeMillis());

         this.clickTimer.reset();

         float upperBound = this.delaySetting.getValue();
         this.delayMultiplier = MathUtils.randomFloat(
            1.0F, upperBound
         );
      }
   }

   private void performClick() {
      if (multiTaskModule.isToggled()) {
         if (ClientAccess.oxygenMinecraft.player.isUsingItem() || ClientAccess.oxygenMinecraft.gui.screen() != null) {
            (this.modeSetting.getValue()).clickDirectly();
            return;
         }
      }

      Key key = (this.modeSetting.getValue()).getKeyMapping().key;

      KeyMapping.click(key);
   }

   public boolean shouldProtectFriend(Entity target) {
      if (this.isToggled()) {
         if (this.friendProtectSetting.getValue() && target instanceof Player playerTarget) {
            Player friendTarget = playerTarget;

            if (ClientContext.socialRegistry.isFriendPlayer(friendTarget)) {
               return true;
            }
         }
      }

      return false;
   }

   public static void bindModules(ModuleRegistry registry) {
      multiTaskModule = (MultiTaskModule)registry.getModule(
         MultiTaskModule.class
      );
   }

   public AutoClickerModule() {
      super("AutoClicker", "Spam mouse buttons.", ModuleCategory.COMBAT, new String[0]);
      this.modeSetting = this.add(new EnumSetting<>("Mode", AutoClickerModule.ModeChoice.LEFT));
      this.cpsSetting = this.add(new NumberSetting<>("CPS", 8.0F, 1.0F, 20.0F));
      this.delaySetting = this.add(new NumberSetting<>("Delay", 1.0F, 1.0F, 3.0F)
         .withUnit("x").setBoundaryLabel("Off", SettingLabelCondition.MIN));
      this.friendProtectSetting = this.add(new BooleanSetting("FriendProtect", true));
      this.clickTimer = new ElapsedTimer();

      this.delayMultiplier = 1.0F;
      this.recentClickTimes = new ArrayList<>();
   }

   public enum ModeChoice implements NamedEntry {
      LEFT("Left"),
      RIGHT("Right");

      private final String displayName;

      @Override
      public String getName() {
         return this.displayName;
      }

      ModeChoice(String displayName) {
         this.displayName = displayName;
      }

      public KeyMapping getKeyMapping() {
         return this == LEFT
            ? ClientAccess.oxygenMinecraft.options.keyAttack
            : ClientAccess.oxygenMinecraft.options.keyUse;
      }

      public void clickDirectly() {
         if (this == LEFT) {
            ((MinecraftAccessor)ClientAccess.oxygenMinecraft).attack();
         } else {
            ((MinecraftAccessor)ClientAccess.oxygenMinecraft).interact();
         }
      }
   }
}
