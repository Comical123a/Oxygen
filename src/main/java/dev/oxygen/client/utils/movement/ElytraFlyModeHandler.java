package dev.oxygen.client.utils.movement;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.events.LivingEntityRotationEvent;
import dev.oxygen.client.events.PacketEvent;
import dev.oxygen.client.events.RotationRequestEvent;
import dev.oxygen.client.events.FireworkRocketEntityTickEvent;
import dev.oxygen.client.events.LocalPlayerMoveEvent;
import dev.oxygen.client.events.LocalPlayerSendPositionEvent;
import dev.oxygen.client.events.LocalPlayerTickEvent;
import dev.oxygen.client.events.LocalPlayerPreTickEvent;
import dev.oxygen.client.events.MinecraftRunTickEvent;
import dev.oxygen.client.modules.movement.ElytraFlyModule;

public abstract class ElytraFlyModeHandler implements ClientAccess {
   protected final ElytraFlyModule module;

   protected ElytraFlyModeHandler(ElytraFlyModule module) {
      this.module = module;
   }

   public void onEnable() {
   }

   public void onDisable() {
   }

   public void handleFireworkTick(FireworkRocketEntityTickEvent event) {
   }

   public void handlePrePlayerTick(LocalPlayerPreTickEvent event) {
   }

   public void handleOutgoingPacket(
      PacketEvent.Send event
   ) {
   }

   public void handlePlayerTick(LocalPlayerTickEvent event) {
   }

   public void handleMovement(LocalPlayerMoveEvent event) {
   }

   public void handleTravelRotation(LivingEntityRotationEvent event) {
   }

   public void handleClientTick(MinecraftRunTickEvent event) {
   }

   public void handleRotationManagerEvent(RotationRequestEvent event) {
   }

   public void handleIncomingPacket(
      PacketEvent.Receive event
   ) {
   }

   public void handleSendPosition(LocalPlayerSendPositionEvent event) {
   }
}
