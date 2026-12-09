package dev.oxygen.client.utils.network;

import dev.oxygen.client.ClientAccess;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.world.entity.Entity;

public final class InteractPacketUtils implements ClientAccess {
   private InteractPacketUtils() {
   }

   public static Entity getEntity(ServerboundInteractPacket packet) {
      ClientLevel level = ClientAccess.oxygenMinecraft.level;
      return level.getEntity(packet.entityId());
   }

   public static Action getAction(ServerboundInteractPacket packet) {
      if (packet.location() != null) {
         return Action.INTERACT_AT;
      }
      return packet.hand() == null ? Action.ATTACK : Action.INTERACT;
   }

   public enum Action {
      INTERACT,
      ATTACK,
      INTERACT_AT
   }
}
