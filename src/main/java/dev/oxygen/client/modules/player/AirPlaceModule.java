package dev.oxygen.client.modules.player;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.events.EventHandler;
import dev.oxygen.client.events.LocalPlayerPreTickEvent;
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.settings.NumberSetting;
import dev.oxygen.client.settings.Setting;
import dev.oxygen.client.utils.world.BlockInteractionUtils;
import dev.oxygen.mixin.MinecraftAccessor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class AirPlaceModule extends Module {
   /** Vanilla right-click delay, in ticks. */
   private static final int USE_COOLDOWN_TICKS = 4;

   public final Setting<Float> rangeSetting;

   public AirPlaceModule() {
      super("AirPlace", "Allows you to place anything in air", ModuleCategory.PLAYER, new String[0]);
      this.rangeSetting = this.add(new NumberSetting<>("Range", 4.5F, 1.0F, 6.0F));
   }

   @EventHandler
   private void onPreTick(LocalPlayerPreTickEvent event) {
      if (this.isWorldUnavailable()) {
         return;
      }

      MinecraftAccessor accessor = (MinecraftAccessor)ClientAccess.oxygenMinecraft;
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;

      // Only act while a block is being placed by hand: no open screen, use key held, off cooldown.
      if (ClientAccess.oxygenMinecraft.gui.screen() != null
         || !ClientAccess.oxygenMinecraft.options.keyUse.isDown()
         || accessor.getItemUseCooldown() > 0) {
         return;
      }

      // If the crosshair is on a block or entity, vanilla placement/interaction handles it.
      HitResult hitResult = ClientAccess.oxygenMinecraft.hitResult;
      if (hitResult != null && hitResult.getType() != HitResult.Type.MISS) {
         return;
      }

      InteractionHand hand = InteractionHand.MAIN_HAND;
      ItemStack stack = player.getItemInHand(hand);
      if (!(stack.getItem() instanceof BlockItem)) {
         return;
      }

      Vec3 eye = player.getEyePosition();
      Vec3 hitPosition = eye.add(player.getLookAngle().scale(this.rangeSetting.getValue()));
      BlockPos position = BlockPos.containing(hitPosition);

      if (BlockInteractionUtils.placeBlock(position, hitPosition, null, true, hand)) {
         accessor.setItemUseCooldown(USE_COOLDOWN_TICKS);
      }
   }
}
