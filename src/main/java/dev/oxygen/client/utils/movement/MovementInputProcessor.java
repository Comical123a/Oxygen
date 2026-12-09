package dev.oxygen.client.utils.movement;

import dev.oxygen.client.integrations.ProtocolCompatibility;
import dev.oxygen.client.integrations.ProtocolVersionAccess;

import dev.oxygen.client.ClientAccess;

import dev.oxygen.mixin.LocalPlayerAccessor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;

public final class MovementInputProcessor implements ClientAccess {
   public void applyInputPreservingBobbing() {
      float previousYawBob = ClientAccess.oxygenMinecraft.player.yBobO;
      float previousPitchBob = ClientAccess.oxygenMinecraft.player.xBobO;
      float pitchBob = ClientAccess.oxygenMinecraft.player.xBob;
      float yawBob = ClientAccess.oxygenMinecraft.player.yBob;
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;

      player.applyInput();
      ClientAccess.oxygenMinecraft.player.yBobO = previousYawBob;
      ClientAccess.oxygenMinecraft.player.xBobO = previousPitchBob;
      ClientAccess.oxygenMinecraft.player.xBob = pitchBob;
      ClientAccess.oxygenMinecraft.player.yBob = yawBob;
   }

   public Vec2 normalizeInput(Vec2 input) {
      ProtocolVersionAccess targetVersion = ProtocolCompatibility.getTargetVersion();
      if (targetVersion.olderEq_1_21_4()) {
         return ((LocalPlayerAccessor)ClientAccess.oxygenMinecraft.player)
            .oxygen$applyMovementSpeedFactors(input);
      }

      return input.normalized();
   }

   public MovementDirection getRelativeDirection(float movementYaw, float rotationYaw) {
      double difference = (Mth.degreesDifference(movementYaw, rotationYaw) + 360.0D) % 360.0D;
      MovementDirection[] directions = MovementDirection.values();
      return directions[(int)Math.round(difference / 45.0D) % directions.length];
   }
}
