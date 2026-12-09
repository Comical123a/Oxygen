package dev.oxygen.client.utils.movement;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.events.ClientPacketListenerHandleExplosionEvent;
import dev.oxygen.client.events.ClientPacketListenerHandleSetEntityMotionEvent;
import dev.oxygen.client.events.PacketEvent;
import dev.oxygen.client.events.FishingHookPullEntityEvent;
import dev.oxygen.client.events.LocalPlayerSendPositionEvent;
import dev.oxygen.client.events.MultiPlayerGameModeUseItemOnEvent;
import dev.oxygen.client.modules.movement.VelocityModule;

public abstract class VelocityModeHandler implements ClientAccess {
   protected final VelocityModule velocityModule;

   public VelocityModeHandler(VelocityModule velocityModule) {
      this.velocityModule = velocityModule;
   }

   public void onDisable() {
   }

   public void onExplosion(
      ClientPacketListenerHandleExplosionEvent event
   ) {
   }

   public void onEntityMotion(
      ClientPacketListenerHandleSetEntityMotionEvent event
   ) {
   }

   public void onSendPacket(
      PacketEvent.Send event
   ) {
   }

   public void onUseItemOn(MultiPlayerGameModeUseItemOnEvent event) {
   }

   public void onFishingPull(FishingHookPullEntityEvent event) {
   }

   public void onSendPosition(LocalPlayerSendPositionEvent event) {
   }

   public void onReceivePacket(
      PacketEvent.Receive event
   ) {
   }

   public void onTick() {
   }
}
