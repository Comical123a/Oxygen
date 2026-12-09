package dev.oxygen.client.modules.movement;


import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.events.ClientPacketListenerHandleExplosionEvent;
import dev.oxygen.client.events.ClientPacketListenerHandleSetEntityMotionEvent;
import dev.oxygen.client.events.PacketEvent;
import dev.oxygen.client.events.EventHandler;
import dev.oxygen.client.events.FishingHookPullEntityEvent;
import dev.oxygen.client.events.LocalPlayerMoveTowardsClosestSpaceEvent;
import dev.oxygen.client.events.LocalPlayerSendPositionEvent;
import dev.oxygen.client.events.LocalPlayerPreTickEvent;
import dev.oxygen.client.events.MultiPlayerGameModeUseItemOnEvent;
import dev.oxygen.client.utils.movement.VelocityModeHandler;
import dev.oxygen.client.utils.movement.GrimVelocityHandler;
import dev.oxygen.client.utils.movement.WallsVelocityHandler;
import dev.oxygen.client.render.FontRenderer;
import dev.oxygen.client.utils.inventory.EnchantmentUtils;
import dev.oxygen.client.managers.ModuleRegistry;
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.settings.BooleanSetting;
import dev.oxygen.client.settings.EnumSetting;
import dev.oxygen.client.settings.NamedEntry;
import dev.oxygen.client.settings.NumberSetting;
import dev.oxygen.client.settings.Setting;
import dev.oxygen.client.utils.math.MathUtils;

import dev.oxygen.client.managers.RotationManager;
import java.util.function.Predicate;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.item.enchantment.Enchantments;

public class VelocityModule extends Module {
   public final Setting<ModeChoice> modeSetting;
   public final Setting<Integer> horizontalSetting;
   public final Setting<Integer> verticalSetting;
   public final Setting<Boolean> inverseSetting;
   public final Setting<Boolean> reduceSetting;
   public final Setting<Boolean> staticSetting;
   public final Setting<Boolean> sourcesSetting;
   public final Setting<Boolean> explosionsSetting;
   public final Setting<Boolean> pushSetting;
   public final Setting<Boolean> liquidsSetting;
   public final Setting<Boolean> fishingBobberSetting;
   private final EnumSelectionMap<VelocityModeHandler> modeHandlers;
   private boolean lungeMotionPending;

   @Override
   public String getInfo() {
      if (this.modeSetting.getValue() != ModeChoice.PLAIN) {
         ModeChoice mode = this.modeSetting.getValue();
         return FontRenderer.capitalize(mode.getName());
      }

      float horizontalDisplay = MathUtils.floorToDecimals(this.horizontalSetting.getValue(), 1);
      float verticalDisplay = MathUtils.floorToDecimals(this.verticalSetting.getValue(), 1);
      return "H" + horizontalDisplay + "% V" + verticalDisplay + "%";
   }

   @Override
   public void onDisable() {
      this.modeHandlers.getSelected().onDisable();
   }

   public boolean isLungeMotionPending() {
      return this.lungeMotionPending;
   }

   @EventHandler
   private void onClientPacketListenerHandleExplosionEvent(
      ClientPacketListenerHandleExplosionEvent event
   ) {
      this.modeHandlers.getSelected().onExplosion(event);
   }

   @EventHandler
   private void onFishingHookPullEntityEvent(FishingHookPullEntityEvent event) {
      if (this.fishingBobberSetting.getValue() && event.getEntity() == ClientAccess.oxygenMinecraft.player) {
         event.cancel();
      }
      this.modeHandlers.getSelected().onFishingPull(event);
   }

   @EventHandler
   private void onLocalPlayerMoveTowardsClosestSpaceEvent(
      LocalPlayerMoveTowardsClosestSpaceEvent event
   ) {
      if (this.pushSetting.getValue()) {
         event.cancel();
      }
   }

   @EventHandler
   private void onClientPacketListenerHandleSetEntityMotionEvent(
      ClientPacketListenerHandleSetEntityMotionEvent event
   ) {
      this.modeHandlers.getSelected().onEntityMotion(event);
   }

   @EventHandler
   private void onMultiPlayerGameModeUseItemOnEvent(MultiPlayerGameModeUseItemOnEvent event) {
      this.modeHandlers.getSelected().onUseItemOn(event);
   }

   @EventHandler
   private void onConnectionSendPacketEvent(PacketEvent.Send event) {
      if (this.isWorldUnavailable()) {
         return;
      }
      if (event.getPacket() instanceof ServerboundPlayerActionPacket actionPacket
         && Action.STAB == actionPacket.getAction()
         && EnchantmentUtils.hasEnchantment(Enchantments.LUNGE, ClientAccess.oxygenMinecraft.player.getMainHandItem())) {
         this.lungeMotionPending = true;
      }
      this.modeHandlers.getSelected().onSendPacket(event);
   }

   @EventHandler(priority = -200)
   private void onLocalPlayerPreTickEvent(LocalPlayerPreTickEvent event) {
      this.modeHandlers.getSelected().onTick();
   }

   public void setLungeMotionPending(boolean pending) {
      this.lungeMotionPending = pending;
   }

   @EventHandler
   private void onLocalPlayerSendPositionEvent(LocalPlayerSendPositionEvent event) {
      this.modeHandlers.getSelected().onSendPosition(event);
   }

   @EventHandler
   private void onPacketReceive(
      PacketEvent.Receive event
   ) {
      this.modeHandlers.getSelected().onReceivePacket(event);
   }

   public static void bindModules(ModuleRegistry modules) {
      WallsVelocityHandler.bindModules(modules);
   }

   public VelocityModule() {
      super("Velocity", "Cancels all the pushing you receive.", ModuleCategory.MOVEMENT, new String[0]);
      this.modeSetting = this.add(new EnumSetting<>("Mode", VelocityModule.ModeChoice.PLAIN));
      Predicate<Object> horizontalVisibility = ignored -> this.modeSetting.getValue() == ModeChoice.PLAIN;
      this.horizontalSetting = this.add(new NumberSetting<>("Horizontal", 0, 0, 100, horizontalVisibility).withUnit("%"));
      Predicate<Object> verticalVisibility = ignored -> this.modeSetting.getValue() == ModeChoice.PLAIN;
      this.verticalSetting = this.add(new NumberSetting<>("Vertical", 0, 0, 100, verticalVisibility).withUnit("%"));
      Predicate<Object> inverseVisibility = ignored -> this.modeSetting.getValue() == ModeChoice.PLAIN;
      this.inverseSetting = this.add(new BooleanSetting("Inverse", false, inverseVisibility));
      Predicate<Object> reduceVisibility = ignored -> RotationManager.isMovementSyncEnabled() || this.modeSetting.getValue() == ModeChoice.WALLS;
      this.reduceSetting = this.add(new BooleanSetting("Reduce", false, reduceVisibility));
      Predicate<Object> staticVisibility = ignored -> this.modeSetting.getValue() == ModeChoice.WALLS;
      this.staticSetting = this.add(new BooleanSetting("Static", false, staticVisibility).dependsOn(this.reduceSetting));
      this.sourcesSetting = this.add(new BooleanSetting("Sources", false).markAsGroup());
      this.explosionsSetting = this.add(new BooleanSetting("Explosions", true).dependsOn(this.sourcesSetting));
      this.pushSetting = this.add(new BooleanSetting("Push", true).dependsOn(this.sourcesSetting));
      this.liquidsSetting = this.add(new BooleanSetting("Liquids", true).dependsOn(this.sourcesSetting));
      this.fishingBobberSetting = this.add(new BooleanSetting("FishingBobber", true).dependsOn(this.sourcesSetting));
      this.modeHandlers = new EnumSelectionMap<>(this.modeSetting);
      this.modeHandlers.register(ModeChoice.PLAIN, new PlainVelocityHandler(this));
      this.modeHandlers.register(ModeChoice.GRIM, new GrimVelocityHandler(this));
      this.modeHandlers.register(ModeChoice.WALLS, new WallsVelocityHandler(this));
   }

   public enum ModeChoice implements NamedEntry {
      PLAIN("Plain"),
      GRIM("Grim"),
      WALLS("Walls");

      private final String displayName;

      @Override
      public String getName() {
         return this.displayName;
      }

      ModeChoice(String displayName) {
         this.displayName = displayName;
      }
   }
}
