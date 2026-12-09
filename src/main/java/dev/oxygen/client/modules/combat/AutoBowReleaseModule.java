package dev.oxygen.client.modules.combat;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.events.EventHandler;
import dev.oxygen.client.events.LocalPlayerPreTickEvent;
import dev.oxygen.client.utils.network.PacketSender;
import dev.oxygen.client.utils.inventory.InventoryUtils;
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.settings.BooleanSetting;
import dev.oxygen.client.settings.NumberSetting;
import dev.oxygen.client.settings.Setting;

import java.util.function.Predicate;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AutoBowReleaseModule extends Module {
   private final Setting<Integer> delaySetting;
   private final Setting<Boolean> crossbowSetting;
   private boolean releasedDuringUse;

   public AutoBowReleaseModule() {
      super("AutoBowRelease", "Shoots your bow automatically.", ModuleCategory.COMBAT, new String[]{"bowspam"});
      this.delaySetting = this.add(new NumberSetting<>("Delay", 5, 2, 20));
      this.crossbowSetting = this.add(new BooleanSetting("Crossbow", false));
   }

   @EventHandler
   private void onPlayerTick(LocalPlayerPreTickEvent event) {
      if (this.isWorldUnavailable()) {
         return;
      }

      ArrowsModule arrows = (ArrowsModule)ClientContext.getModule(ArrowsModule.class);

      if (arrows != null && arrows.isAutoShooting()) {
         return;
      }
      if (!this.hasArrowAccess()
         || ClientAccess.oxygenMinecraft.gui.screen() != null) {
         return;
      }

      if (this.crossbowSetting.getValue() && this.fireFirstChargedCrossbow()) {
         return;
      }

      this.releaseBowIfReady();
   }

   private void releaseBowIfReady() {
      if (!ClientAccess.oxygenMinecraft.player.isUsingItem()) {
         KeyMapping useKey = ClientAccess.oxygenMinecraft.options.keyUse;
         if (!useKey.isDown()) {
            this.releasedDuringUse = false;
         }
      }

      if (!this.hasArrowAccess()) {
         return;
      }

      if (!this.isBowReadyToRelease()) {
         return;
      }

      ClientAccess.oxygenMinecraft.gameMode.releaseUsingItem(ClientAccess.oxygenMinecraft.player);
      KeyMapping useKey = ClientAccess.oxygenMinecraft.options.keyUse;
      if (useKey.isDown()) {
         InteractionHand usedHand = ClientAccess.oxygenMinecraft.player.getUsedItemHand();
         PacketSender.sendUseItem(usedHand);
         InteractionHand swingHand = InteractionHand.MAIN_HAND;
         PacketSender.sendSwing(swingHand);
      }
      this.releasedDuringUse = true;
   }

   private boolean fireFirstChargedCrossbow() {
      for (InteractionHand hand : InteractionHand.values()) {
         ItemStack stack = ClientAccess.oxygenMinecraft.player.getItemInHand(hand);
         Item crossbowItem = Items.CROSSBOW;

         if (stack.is(crossbowItem) && CrossbowItem.isCharged(stack)) {
            PacketSender.sendUseItem(hand);
            InteractionHand swingHand = InteractionHand.MAIN_HAND;
            PacketSender.sendSwing(swingHand);
            return true;
         }
      }

      return false;
   }

   private boolean hasArrowAccess() {
      if (ClientAccess.oxygenMinecraft.player.isCreative()) {
         return true;
      }

      Predicate<ItemStack> arrowPredicate = candidate -> {
         return candidate.getItem() instanceof ArrowItem;
      };

      return InventoryUtils.countItems(arrowPredicate) > 0;
   }

   private boolean isBowReadyToRelease() {
      int releaseTicks = this.getReleaseTicks();

      if (!ClientAccess.oxygenMinecraft.player.isUsingItem()) {
         return false;
      }

      int useTicks = ClientAccess.oxygenMinecraft.player.getTicksUsingItem();
      if (useTicks < releaseTicks) {
         return false;
      }

      ItemStack useStack = ClientAccess.oxygenMinecraft.player.getUseItem();
      Item bowItem = Items.BOW;

      return useStack.is(bowItem);
   }

   public int getReleaseTicks() {
      return this.delaySetting.getValue() + (this.releasedDuringUse ? 0 : 1);
   }

   public int getInitialReleaseTicks() {
      return this.delaySetting.getValue() + 1;
   }
}
