package dev.oxygen.client.events;

import dev.oxygen.client.ClientAccess;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class VehicleMoveEvent extends LocalPlayerMoveEvent {

   public VehicleMoveEvent(Vec3 velocity) {
      super(velocity, null);
   }

   public static boolean isLocalPlayerVehicle(Object candidate) {
      return ClientAccess.oxygenMinecraft.player == null
         ? false
         : candidate instanceof Entity
            && ClientAccess.oxygenMinecraft.player.getVehicle()
               == candidate;
   }
}
