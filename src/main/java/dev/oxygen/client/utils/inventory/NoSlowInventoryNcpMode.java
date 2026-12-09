package dev.oxygen.client.utils.inventory;

import dev.oxygen.client.events.EventStage;
import dev.oxygen.client.utils.entity.PlayerStateTracker;
import dev.oxygen.client.utils.movement.MovementPhysics;
import dev.oxygen.client.utils.network.PacketSender;

import dev.oxygen.client.utils.ElapsedTimer;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.events.PacketEvent;
import dev.oxygen.client.events.InventoryActionEvent;
import dev.oxygen.client.events.LocalPlayerPreTickEvent;
import dev.oxygen.client.managers.ModuleRegistry;
import dev.oxygen.client.modules.exploit.MultiTaskModule;
import dev.oxygen.client.modules.movement.NoSlowModule;
import dev.oxygen.client.settings.options.MultiTaskModeChoice;
import dev.oxygen.client.settings.options.NoSlowModeChoice;

import dev.oxygen.mixin.ServerboundMovePlayerPacketAccessor;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;

public class NoSlowInventoryNcpMode extends NoSlowInventoryMode {
   private static MultiTaskModule multiTask;
   private final ElapsedTimer airborneTimer = new ElapsedTimer();
   private boolean groundSpoofPending;
   private boolean positionOffsetSent;

   public NoSlowInventoryNcpMode(NoSlowModule noSlow) {
      super(noSlow);
   }

   static {
      multiTask = (MultiTaskModule)ClientContext.getModule(MultiTaskModule.class);
   }

   @Override
   public void onInventoryAction(InventoryActionEvent event) {
      Boolean guiMoveEnabled = this.noSlow.guiMoveSetting.getValue();
      if (!guiMoveEnabled) return;
      NoSlowModule guiModule = this.noSlow;
      if (!guiModule.isGuiMoveAllowed()) return;
      if (event.getStage() == EventStage.Pre) {
         boolean releaseItem = true;
         if (multiTask.getMode() == MultiTaskModeChoice.ALL) {
            releaseItem = this.noSlow.modeSetting.getValue() == NoSlowModeChoice.CONSTANTIAM;
         }
         if (releaseItem && !this.noSlow.releasedUsingItemThisTick) {
            MultiPlayerGameMode gameMode = ClientAccess.oxygenMinecraft.gameMode;
            LocalPlayer releasePlayer = ClientAccess.oxygenMinecraft.player;
            gameMode.releaseUsingItem(releasePlayer);
            this.noSlow.releasedUsingItemThisTick = true;
         }
         if (!MovementPhysics.isLocalPlayerMoving()) return;
         if (ClientContext.playerStateTracker.getGroundedTicks() > 1 && !this.positionOffsetSent) {
            double x = ClientAccess.oxygenMinecraft.player.getX();
            double offsetY = ClientAccess.oxygenMinecraft.player.getY() + 0.0626D;
            double z = ClientAccess.oxygenMinecraft.player.getZ();
            PacketSender.sendPosition(x, offsetY, z, false);
            this.positionOffsetSent = true;
            this.groundSpoofPending = true;
         }
         LocalPlayer sprintPlayer = ClientAccess.oxygenMinecraft.player;
         if (sprintPlayer.isSprinting()) {
            ServerboundPlayerCommandPacket stopSprinting = new ServerboundPlayerCommandPacket(ClientAccess.oxygenMinecraft.player, Action.STOP_SPRINTING);
            PacketSender.send(stopSprinting);
         }
         LocalPlayer shiftPlayer = ClientAccess.oxygenMinecraft.player;
         if (shiftPlayer.isShiftKeyDown()) {
            PlayerStateTracker shiftState = ClientContext.playerStateTracker;
            shiftState.setSneaking(false);
         }
      } else if (event.getStage() == EventStage.Post && MovementPhysics.isLocalPlayerMoving()) {
         LocalPlayer sprintPlayer = ClientAccess.oxygenMinecraft.player;
         if (sprintPlayer.isSprinting()) {
            ServerboundPlayerCommandPacket startSprinting = new ServerboundPlayerCommandPacket(ClientAccess.oxygenMinecraft.player, Action.START_SPRINTING);
            PacketSender.send(startSprinting);
         }
         LocalPlayer shiftPlayer = ClientAccess.oxygenMinecraft.player;
         if (shiftPlayer.isShiftKeyDown()) {
            PlayerStateTracker shiftState = ClientContext.playerStateTracker;
            shiftState.setSneaking(true);
         }
      }
   }

   @Override
   public void onTickStart(LocalPlayerPreTickEvent event) {
      LocalPlayer groundPlayer = ClientAccess.oxygenMinecraft.player;
      if (!groundPlayer.onGround()) {
         this.airborneTimer.reset();
      }
      this.positionOffsetSent = false;
   }

   @Override
   public void onPacketSend(PacketEvent.Send event) {
      if (!(event.getPacket() instanceof ServerboundMovePlayerPacket packet)) return;
      ServerboundMovePlayerPacketAccessor accessor = (ServerboundMovePlayerPacketAccessor)packet;
      Boolean guiMoveEnabled = this.noSlow.guiMoveSetting.getValue();
      if (!guiMoveEnabled || !this.groundSpoofPending) return;
      if (ClientAccess.oxygenMinecraft.player.isHandsBusy()) return;
      LocalPlayer groundPlayer = ClientAccess.oxygenMinecraft.player;
      if (!groundPlayer.onGround()) return;
      ElapsedTimer timer = this.airborneTimer;
      if (!timer.hasElapsed(200L)) return;
      if (ClientAccess.oxygenMinecraft.player.isFallFlying()) return;
      accessor.setOnGround(false);
      this.groundSpoofPending = false;
   }

   public static void bindReferencedModules(ModuleRegistry registry) {
      multiTask = (MultiTaskModule)registry.getModule(
         MultiTaskModule.class
      );
   }
}
