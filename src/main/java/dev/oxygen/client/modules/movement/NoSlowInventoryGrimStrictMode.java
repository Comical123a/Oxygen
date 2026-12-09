package dev.oxygen.client.modules.movement;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.events.PacketEvent;
import dev.oxygen.client.events.InventoryActionEvent;
import dev.oxygen.client.events.LocalPlayerPreTickEvent;
import dev.oxygen.client.events.MultiPlayerGameModeHandleInventoryMouseClickEvent;
import dev.oxygen.client.managers.RotationManager;
import dev.oxygen.client.utils.network.PacketSender;
import dev.oxygen.client.utils.inventory.InventoryUtils;
import dev.oxygen.client.utils.inventory.NoSlowInventoryMode;
import dev.oxygen.client.integrations.ProtocolCompatibility;
import dev.oxygen.mixin.LocalPlayerAccessor;
import java.util.ArrayDeque;
import java.util.Queue;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

public class NoSlowInventoryGrimStrictMode extends NoSlowInventoryMode {
   private final Queue<Runnable> pendingActions = new ArrayDeque<>();
   private boolean flushPending;
   private boolean replayingAction;
   private boolean inputActive;
   private boolean inventoryInputSuppressed;

   private void flushQueuedActions() {
      if (this.pendingActions.isEmpty()) return;
      long attempts = 0L;
      while (!this.pendingActions.isEmpty()) {
         if (++attempts > 50L) break;
         Runnable action = this.pendingActions.poll();
         if (action != null) this.runReplayedAction(action);
      }
      this.pendingActions.clear();
   }

   public NoSlowInventoryGrimStrictMode(NoSlowModule noSlow) {
      super(noSlow);
   }

   private boolean isDelayablePacket(Packet packet) {
      return packet instanceof ServerboundUseItemPacket
         || false
         || packet instanceof PosRot && RotationManager.isSilentRotationMode();
   }

   @Override
   public void onPacketSend(PacketEvent.Send event) {
      if (this.replayingAction) return;
      if (this.usesLegacyClickProtocol()) return;
      Packet packet = event.getPacket();
      if (this.isDelayablePacket(packet) && this.inputActive && !this.pendingActions.isEmpty()) {
         this.queueOrRunAction(() -> {
            PacketSender.send(event.getPacket());
         });
         event.cancel();
      }
      if (event.getPacket() instanceof ServerboundContainerClosePacket closePacket && this.inputActive) {
         this.queueOrRunAction(() -> PacketSender.send(closePacket));
         event.cancel();
      }
      if (event.getPacket() instanceof ServerboundPlayerCommandPacket command) {
         if (command.getAction() == Action.START_FALL_FLYING) {
            this.inputActive = false;
            this.flushQueuedActions();
         }
      }
   }

   @Override
   public void onInventoryClickIntercept(MultiPlayerGameModeHandleInventoryMouseClickEvent.AfterStackHash event) {
      if (this.usesLegacyClickProtocol()) return;
      if (this.replayingAction || !this.inputActive) return;
      int containerId = event.getContainerId();
      int slotId = event.getSlotId();
      int button = event.getButton();
      ContainerInput clickType = event.getClickType();
      this.queueOrRunAction(() -> {
         ClientAccess.oxygenMinecraft.gameMode.handleContainerInput(containerId, slotId, button, clickType, ClientAccess.oxygenMinecraft.player);
      });
      event.cancel();
   }

   @Override
   public void beforeMenuClick(MultiPlayerGameModeHandleInventoryMouseClickEvent.BeforeContainerClick event) {
      if (this.usesLegacyClickProtocol()) return;
      if (this.replayingAction) {
         event.cancel();
      }
   }

   @Override
   public void onTickStart(LocalPlayerPreTickEvent event) {
      if (this.flushPending) {
         this.flushQueuedActions();
         this.flushPending = false;
      }
      this.inputActive = this.hasPlayerInput();
      boolean keepPendingFlush = false;
      if (this.inputActive && ClientAccess.oxygenMinecraft.gui.screen() instanceof AbstractContainerScreen) {
         ItemStack cursorStack = InventoryUtils.getCarriedStack();
         keepPendingFlush = !cursorStack.isEmpty();
      }
      if (!keepPendingFlush) this.flushPending = !this.pendingActions.isEmpty();
      if (this.flushPending) {
         ClientContext.inputOverrides.requestReset();
         ClientAccess.oxygenMinecraft.player.setSprinting(false);
      }
   }

   @Override
   public void onInventoryAction(InventoryActionEvent event) {
      if (this.usesLegacyClickProtocol() && !this.inventoryInputSuppressed) {
         Input emptyInput = new Input(false, false, false, false, false, false, false);
         PacketSender.send(new ServerboundPlayerInputPacket(emptyInput));
         PacketSender.sendPlayerCommand(Action.STOP_SPRINTING);
         ((LocalPlayerAccessor)ClientAccess.oxygenMinecraft.player).oxygen$setLastPlayerInput(emptyInput);
         ((LocalPlayerAccessor)ClientAccess.oxygenMinecraft.player).oxygen$setLastSprinting(false);
         ClientContext.inputOverrides.blockSprint();
         this.inventoryInputSuppressed = true;
      }
   }

   private boolean canQueueInCurrentScreen() {
      if (ClientAccess.oxygenMinecraft.gui.screen() instanceof AbstractContainerScreen screen) {
         if (!this.noSlow.containersSetting.getValue()) {
            return screen.getMenu() == ClientAccess.oxygenMinecraft.player.inventoryMenu;
         }
      }
      return true;
   }

   private boolean hasPlayerInput() {
      Input input = ClientAccess.oxygenMinecraft.player.input.keyPresses;
      if (input.forward()) return true;
      if (input.backward()) return true;
      if (input.left()) return true;
      if (input.right()) return true;
      if (input.jump()) return true;
      if (input.shift()) return true;
      return input.sprint();
   }

   private synchronized void runReplayedAction(Runnable action) {
      this.replayingAction = true;
      action.run();
      this.replayingAction = false;
   }

   @Override
   public void onPlayerAiStep() {
      if (this.flushPending || this.inventoryInputSuppressed) {
         ClientAccess.oxygenMinecraft.player.setSprinting(false);
      }
   }

   public boolean isReplayingAction() {
      return this.replayingAction;
   }

   @Override
   public void onTickBeforePassengerCheck() {
      this.inputActive = this.hasPlayerInput();
      this.inventoryInputSuppressed = false;
   }

   private boolean usesLegacyClickProtocol() {
      return ProtocolCompatibility.getTargetVersion().olderEq_1_21_5();
   }

   public synchronized void queueOrRunAction(Runnable action) {
      if (this.replayingAction) return;
      if (this.noSlow.guiMoveSetting.getValue()) {
         if (this.canQueueInCurrentScreen()) {
            this.pendingActions.add(action);
            return;
         }
      }
      this.runReplayedAction(action);
   }
}
