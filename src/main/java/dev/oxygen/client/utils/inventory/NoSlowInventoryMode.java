package dev.oxygen.client.utils.inventory;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.events.PacketEvent;
import dev.oxygen.client.events.InventoryActionEvent;
import dev.oxygen.client.events.LocalPlayerPreTickEvent;
import dev.oxygen.client.events.MultiPlayerGameModeHandleInventoryMouseClickEvent;
import dev.oxygen.client.modules.movement.NoSlowModule;

public class NoSlowInventoryMode implements ClientAccess {
   protected final NoSlowModule noSlow;

   public NoSlowInventoryMode(NoSlowModule noSlow) {
      this.noSlow = noSlow;
   }

   public void onPacketSend(
      PacketEvent.Send event
   ) {
   }

   public void onTickStart(LocalPlayerPreTickEvent event) {
   }

   public void onInventoryAction(InventoryActionEvent event) {
   }

   public void beforeMenuClick(
      MultiPlayerGameModeHandleInventoryMouseClickEvent.BeforeContainerClick event
   ) {
   }

   public void onInventoryClickIntercept(
      MultiPlayerGameModeHandleInventoryMouseClickEvent.AfterStackHash event
   ) {
   }

   public void onPlayerAiStep() {
   }

   public void onTickBeforePassengerCheck() {
   }
}
