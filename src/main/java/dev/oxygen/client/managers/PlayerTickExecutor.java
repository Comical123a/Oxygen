package dev.oxygen.client.managers;

import dev.oxygen.client.access.LocalPlayerTickAccess;

import dev.oxygen.client.ClientAccess;

import dev.oxygen.mixin.LivingEntityAccessor;
import net.minecraft.world.phys.Vec3;

public final class PlayerTickExecutor implements ClientAccess {
   private static boolean runningExtraTick;
   private PlayerTickExecutor() {
   }

   public static boolean isRunningExtraTick() {
      return runningExtraTick;
   }

   public static void runExtraTick() {
      runningExtraTick = true;
      int useItemRemainingTicks = ClientAccess.oxygenMinecraft.player.getUseItemRemainingTicks();
      float moveDistance = ClientAccess.oxygenMinecraft.player.moveDist;
      float walkAnimationSpeed = ClientAccess.oxygenMinecraft.player.walkAnimation.speed();
      float walkDistance = ClientAccess.oxygenMinecraft.player.avatarState().walkDist;
      float previousWalkDistance = ClientAccess.oxygenMinecraft.player.avatarState().walkDistO;
      float verticalBob = ClientAccess.oxygenMinecraft.player.yBob;
      float previousVerticalBob = ClientAccess.oxygenMinecraft.player.yBobO;
      float horizontalBob = ClientAccess.oxygenMinecraft.player.xBob;
      float previousHorizontalBob = ClientAccess.oxygenMinecraft.player.xBobO;
      Vec3 previousPosition = new Vec3(
         ClientAccess.oxygenMinecraft.player.xo,
         ClientAccess.oxygenMinecraft.player.yo,
         ClientAccess.oxygenMinecraft.player.zo
      );
      int attackStrengthTicks = ClientAccess.oxygenMinecraft.player.attackStrengthTicker;
      LocalPlayerTickAccess baseTickPlayer = (LocalPlayerTickAccess)ClientAccess.oxygenMinecraft.player;
      baseTickPlayer.superTick();
      LocalPlayerTickAccess eventResetPlayer = (LocalPlayerTickAccess)ClientAccess.oxygenMinecraft.player;
      eventResetPlayer.resetEvent();
      ClientAccess.oxygenMinecraft.player.attackStrengthTicker = attackStrengthTicks;
      ((LivingEntityAccessor)ClientAccess.oxygenMinecraft.player)
         .setItemUseTimeLeft(useItemRemainingTicks);
      ClientAccess.oxygenMinecraft.player.moveDist = moveDistance;
      ClientAccess.oxygenMinecraft.player.walkAnimation.setSpeed(walkAnimationSpeed);
      ClientAccess.oxygenMinecraft.player.avatarState().walkDist = walkDistance;
      ClientAccess.oxygenMinecraft.player.avatarState().walkDistO = previousWalkDistance;
      ClientAccess.oxygenMinecraft.player.yBob = verticalBob;
      ClientAccess.oxygenMinecraft.player.yBobO = previousVerticalBob;
      ClientAccess.oxygenMinecraft.player.xBob = horizontalBob;
      ClientAccess.oxygenMinecraft.player.xBobO = previousHorizontalBob;
      LocalPlayerTickAccess movementPacketPlayer = (LocalPlayerTickAccess)ClientAccess.oxygenMinecraft.player;
      movementPacketPlayer.sendMovementPacketsWrapper();
      LocalPlayerTickAccess rotationResetPlayer = (LocalPlayerTickAccess)ClientAccess.oxygenMinecraft.player;
      rotationResetPlayer.resetRotations();
      ClientAccess.oxygenMinecraft.player.xo = previousPosition.x;
      ClientAccess.oxygenMinecraft.player.yo = previousPosition.y;
      ClientAccess.oxygenMinecraft.player.zo = previousPosition.z;
      runningExtraTick = false;
   }

}
