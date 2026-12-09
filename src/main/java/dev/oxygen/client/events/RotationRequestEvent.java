package dev.oxygen.client.events;

import dev.oxygen.client.ClientAccess;

public final class RotationRequestEvent extends CancellableEvent implements ClientAccess {

   public float getPlayerPitch() {
      return ClientAccess.oxygenMinecraft.player.getXRot();
   }

   public float getPlayerYaw() {
      return ClientAccess.oxygenMinecraft.player.getYRot();
   }
}
