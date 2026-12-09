package dev.oxygen.client.modules.combat;

import net.minecraft.tags.ItemTags;

import dev.oxygen.client.managers.RotationManager;
import dev.oxygen.client.managers.SocialRegistry;
import dev.oxygen.client.render.RenderUtils;
import dev.oxygen.client.utils.inventory.ItemUtils;


import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.events.EventHandler;
import dev.oxygen.client.events.WorldRenderEvent;
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.settings.BooleanSetting;
import dev.oxygen.client.settings.NumberSetting;
import dev.oxygen.client.settings.Setting;
import dev.oxygen.client.utils.math.MathConstants;
import java.util.Comparator;
import java.util.stream.Stream;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;

public class AimAssistModule extends Module {
   private final Setting<Float> rangeSetting;
   private final Setting<Float> speedSetting;
   private final Setting<Float> fovSetting;
   private final Setting<Boolean> onlyWeaponSetting;
   private final Setting<Boolean> ignoreInvisibleSetting;
   private final Setting<Boolean> lockTargetSetting;
   private final Setting<Boolean> friendsSetting;
   private final Setting<Boolean> instantSetting;
   private AbstractClientPlayer targetPlayer;

   public AimAssistModule() {
      super("AimAssist", "Helps you aiming at players.", ModuleCategory.COMBAT, new String[0]);
      this.rangeSetting = this.add(new NumberSetting<>("Range", 4.0F, 1.0F, 6.0F).withUnit("m"));
      this.speedSetting = this.add(new NumberSetting<>("Speed", 1.0F, 0.1F, 15.0F));
      this.fovSetting = this.add(new NumberSetting<>("Fov", 90.0F, 1.0F, 360.0F));
      this.onlyWeaponSetting = this.add(new BooleanSetting("OnlyWeapon", true));
      this.ignoreInvisibleSetting = this.add(new BooleanSetting("IgnoreInvisible", true));
      this.lockTargetSetting = this.add(new BooleanSetting("LockTarget", true));
      this.friendsSetting = this.add(new BooleanSetting("Friends", true));
      this.instantSetting = this.add(new BooleanSetting("Instant", false));
   }

   @EventHandler
   private void onWorldRender(WorldRenderEvent.Main event) {
      if (ClientAccess.oxygenMinecraft.gui.screen() != null) {
         return;
      }

      if (!(ClientAccess.oxygenMinecraft.player.getMainHandItem().is(ItemTags.AXES))) {
         if (!ItemUtils.isSword(ClientAccess.oxygenMinecraft.player.getMainHandItem())) {
            if (this.onlyWeaponSetting.getValue()) {
               return;
            }
         }
      }

      boolean keepTarget = false;
      if (this.targetPlayer != null) {
         keepTarget = this.lockTargetSetting.getValue();
      }
      if (!keepTarget) {
         Stream<AbstractClientPlayer> players = ClientAccess.oxygenMinecraft.level.players().stream();
         Comparator<AbstractClientPlayer> byDistance = Comparator.comparing(candidate -> {
            return ClientAccess.oxygenMinecraft.player.distanceTo(candidate);
         });
         this.targetPlayer = players.sorted(byDistance).filter(this::isValidTarget).findFirst().orElse(null);
      }

      AbstractClientPlayer checkedTarget = this.targetPlayer;

      if (!this.isValidTarget(checkedTarget)) {
         this.targetPlayer = null;
         return;
      }
      if (ClientAccess.oxygenMinecraft.crosshairPickEntity == this.targetPlayer) {
         return;
      }

      if (this.instantSetting.getValue()) {
         AbstractClientPlayer aimedTarget = this.targetPlayer;

         AABB bounds = aimedTarget.getBoundingBox();
         Vec3 center = bounds.getCenter();
         float[] rotations = RotationManager.getRotationsToPosition(center);
         float yaw = rotations[0];
         LocalPlayer yawPlayer = ClientAccess.oxygenMinecraft.player;
         yawPlayer.setYRot(yaw);
         float pitch = rotations[1];

         ClientAccess.oxygenMinecraft.player.setXRot(pitch);
      } else {
         AbstractClientPlayer aimedTarget = this.targetPlayer;
         double yawDifference = yawDifference(aimedTarget);
         if (!(yawDifference > 1.0D) && !(yawDifference < -1.0D)) {
            return;
         }

         Float speedValue = this.speedSetting.getValue();
         double scaledDifference = yawDifference * speedValue.floatValue();
         float yawStep = (float)(scaledDifference * 0.009999999776482582D);
         LocalPlayer yawPlayer = ClientAccess.oxygenMinecraft.player;
         LocalPlayer viewPlayer = ClientAccess.oxygenMinecraft.player;
         float partialTick = RenderUtils.getPartialTick();
         float nextYaw = viewPlayer.getViewYRot(partialTick) - yawStep;
         yawPlayer.setYRot(nextYaw);
      }
   }

   private boolean isValidTarget(Entity entity) {
      if (!(entity instanceof Player) || entity == ClientAccess.oxygenMinecraft.player) {
         return false;
      }

      if (!entity.isAlive()) {
         return false;
      }

      if (this.ignoreInvisibleSetting.getValue() && entity.isInvisible()) {
         return false;
      }

      double fieldOfView = (this.fovSetting.getValue()).floatValue();
      if (!isWithinFov(entity, fieldOfView)) {
         return false;
      }

      float distance = ClientAccess.oxygenMinecraft.player.distanceTo(entity);

      Float rangeValue = this.rangeSetting.getValue();
      if (!(distance <= rangeValue)) {
         return false;
      }

      if (this.friendsSetting.getValue()) {
         SocialRegistry socialRegistry = ClientContext.socialRegistry;

         String name = ((Player)entity).getGameProfile().name();

         if (socialRegistry.isFriendName(name)) {
            return false;
         }
      }
      return hasLineOfSight(entity);
   }

   private boolean hasLineOfSight(Entity entity) {
      Vec3 start = new Vec3(ClientAccess.oxygenMinecraft.player.getX(),
         ClientAccess.oxygenMinecraft.player.getY() + ClientAccess.oxygenMinecraft.player.getEyeHeight(),
         ClientAccess.oxygenMinecraft.player.getZ());
      Vec3 feet = new Vec3(entity.getX(), entity.getY(), entity.getZ());
      ClientLevel feetWorld = ClientAccess.oxygenMinecraft.level;
      ClipContext feetRay = new ClipContext(start, feet, Block.COLLIDER, Fluid.NONE, ClientAccess.oxygenMinecraft.player);

      BlockHitResult feetHit = ((BlockGetter)feetWorld).clip(feetRay);
      if (feetHit.getType() == Type.MISS) {
         return true;
      }
      Vec3 eyes = new Vec3(entity.getX(), entity.getY() + entity.getEyeHeight(), entity.getZ());
      ClientLevel eyesWorld = ClientAccess.oxygenMinecraft.level;
      ClipContext eyesRay = new ClipContext(start, eyes, Block.COLLIDER, Fluid.NONE, ClientAccess.oxygenMinecraft.player);
      BlockHitResult eyesHit = ((BlockGetter)eyesWorld).clip(eyesRay);
      return eyesHit.getType() == Type.MISS;
   }

   private static double yawDifference(Entity entity) {
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      float partialTick = RenderUtils.getPartialTick();

      float viewYaw = player.getViewYRot(partialTick);
      double difference = (viewYaw - yawToEntity(entity))
         % MathConstants.FULL_TURN_DEGREES;
      double wrapped = (difference + 540.0D)
         % MathConstants.FULL_TURN_DEGREES;
      return wrapped - 180.0D;
   }

   private static boolean isWithinFov(Entity entity, double fieldOfView) {
      fieldOfView = (float)(fieldOfView * MathConstants.ONE_HALF);
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      float partialTick = RenderUtils.getPartialTick();

      float viewYaw = player.getViewYRot(partialTick);
      double difference = (viewYaw - yawToEntity(entity))
         % MathConstants.FULL_TURN_DEGREES;
      double wrapped = (difference + 540.0D)
         % MathConstants.FULL_TURN_DEGREES;
      double yawDifference = wrapped - 180.0D;
      return yawDifference > 0.0 && yawDifference < fieldOfView || -fieldOfView < yawDifference && yawDifference < 0.0;
   }

   private static float yawToEntity(Entity entity) {
      double targetX = entity.getX();
      LocalPlayer xPlayer = ClientAccess.oxygenMinecraft.player;

      double deltaX = targetX - xPlayer.getX();
      double targetZ = entity.getZ();
      LocalPlayer zPlayer = ClientAccess.oxygenMinecraft.player;
      double deltaZ = targetZ - zPlayer.getZ();
      double angle = Math.atan2(deltaX, deltaZ);
      double degrees = angle * 57.2957795D;
      return (float)(degrees * -1.0D);
   }
}
