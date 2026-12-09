package dev.oxygen.client.utils.movement;

import dev.oxygen.client.events.EventStage;
import dev.oxygen.client.managers.RotationManager;
import dev.oxygen.client.utils.entity.PlayerStateUtils;
import dev.oxygen.client.utils.math.Vec3Utils;
import dev.oxygen.client.utils.network.PacketSender;

import static dev.oxygen.client.utils.math.MathConstants.NINETY_DEGREES;

import static dev.oxygen.client.utils.math.MathConstants.FORTY_FIVE_DEGREES;

import dev.oxygen.client.utils.ElapsedTimer;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.events.LivingEntityRotationEvent;
import dev.oxygen.client.events.PacketEvent;
import dev.oxygen.client.events.LocalPlayerMoveEvent;
import dev.oxygen.client.events.LocalPlayerSendPositionEvent;
import dev.oxygen.client.events.LocalPlayerTickEvent;
import dev.oxygen.client.events.LocalPlayerPreTickEvent;
import dev.oxygen.client.events.MinecraftRunTickEvent;
import dev.oxygen.client.managers.ModuleRegistry;
import dev.oxygen.client.modules.movement.ElytraFlyModule;
import dev.oxygen.client.modules.movement.ObstaclePasserModule;

import dev.oxygen.mixin.ServerboundMovePlayerPacketAccessor;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Queue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class BounceElytraFlyHandler extends ElytraFlyModeHandler {

   private static ObstaclePasserModule obstaclePasserModule;
   private final ElapsedTimer normalFlightRetryTimer = new ElapsedTimer();
   private final Queue<Packet<?>> queuedPackets = new ArrayDeque<>();
   private int bounceCooldownTicks;
   private int bounceInputTicks;
   private boolean durabilityBypassAtTickStart;
   private boolean fallFlyingAtTickStart;
   private boolean diagonalPacketPending;
   private float automaticPitch = 90.0F;

   private void flushQueuedPackets() {
      if (this.isWorldUnavailable()) {
         this.queuedPackets.clear();
      } else {
         while (!this.queuedPackets.isEmpty()) {
            Packet<?> packet = this.queuedPackets.poll();
            if (packet == null) {
               break;
            }
            PacketSender.sendDirect(packet);
         }
      }
   }

   public BounceElytraFlyHandler(ElytraFlyModule module) {
      super(module);
   }

   @Override
   public void onEnable() {
      this.bounceInputTicks = 0;
      this.diagonalPacketPending = this.module.diagonalSetting.getValue()
         && this.module.packetSetting.getValue();
   }

   @Override
   public void onDisable() {
      ClientAccess.oxygenMinecraft.options.keyJump.setDown(false);
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      player.setSprinting(false);
      this.flushQueuedPackets();
   }

   private boolean canApplyBounce() {
      return this.durabilityBypassAtTickStart || this.module.isElytraEquipped();
   }

   @Override
   public void handlePrePlayerTick(LocalPlayerPreTickEvent event) {
      if (this.diagonalPacketPending) {
         return;
      }
      this.fallFlyingAtTickStart = PlayerStateUtils.isFallFlying();
      if (!this.isObstaclePasserActive() && this.canApplyBounce()
         && !this.module.isItemUseSlowingFlight()) {
         ClientContext.inputOverrides.requestJump(this.bounceInputTicks != 2);
         ClientContext.inputOverrides.requestForward(true);
         ClientContext.inputOverrides.requestSprint(true);
         ClientContext.inputOverrides.requestForwardMovement(1.0F);
         ClientAccess.oxygenMinecraft.player.setSprinting(true);
         this.bounceInputTicks++;
      } else {
         this.bounceInputTicks = 0;
      }

      this.durabilityBypassAtTickStart = this.module.isDurabilityBypassActive();
      if (ClientAccess.oxygenMinecraft.player.isFallFlying()) {
         int groundedTicks = ClientContext.playerStateTracker.getGroundedTicks();
         if (groundedTicks > 5) {
            ClientAccess.oxygenMinecraft.player.stopFallFlying();
            return;
         }
      }

      boolean bounceAllowed = this.canApplyBounce();
      if (PlayerStateUtils.isInLiquid(ClientAccess.oxygenMinecraft.player)) {
         return;
      }
      if (PlayerStateUtils.isInCobweb(ClientAccess.oxygenMinecraft.player) || this.module.isItemUseSlowingFlight()) {
         return;
      }
      if (this.isObstaclePasserActive() || !bounceAllowed) {
         return;
      }
      if (!PlayerStateUtils.isFallFlying()) {
         int takeoffGroundedTicks = ClientContext.playerStateTracker.getGroundedTicks();
         if (takeoffGroundedTicks < 3 && !this.durabilityBypassAtTickStart) {
            ClientAccess.oxygenMinecraft.player.stopFallFlying();
            PacketSender.sendStartFallFlying();
         }
      }
      if (!ClientAccess.oxygenMinecraft.player.horizontalCollision && MovementPhysics.isLocalPlayerMoving()) {
         ClientAccess.oxygenMinecraft.player.setSprinting(true);
         if (ClientAccess.oxygenMinecraft.player.isFallFlying()) {
            ClientAccess.oxygenMinecraft.player.setShiftKeyDown(false);
         }
      }
      Boolean pitchLocked = this.module.pitchLockSetting.getValue();
      if (pitchLocked) {
         Boolean silent = this.module.silentSetting.getValue();
         if (!silent) {
            LocalPlayer pitchPlayer = ClientAccess.oxygenMinecraft.player;
            Float pitchValue = this.getPitch();
            float configuredPitch = pitchValue;
            pitchPlayer.setXRot(configuredPitch);
         }
      }
   }

   @Override
   public void handleOutgoingPacket(PacketEvent.Send event) {
      if (this.isObstaclePasserActive() || this.diagonalPacketPending
         || !this.fallFlyingAtTickStart || !this.canApplyBounce()) {
         return;
      }
      if (event.getPacket() instanceof ServerboundMovePlayerPacketAccessor packetAccess) {
         Boolean silent = this.module.silentSetting.getValue();
         if (silent) {
            Boolean pitchLocked = this.module.pitchLockSetting.getValue();
            if (pitchLocked && !this.module.isItemUseSlowingFlight()) {
               Float configuredPitch = this.getPitch();
               packetAccess.setPitch(configuredPitch);
            }
         }
      }
      Boolean compensate = this.module.compensateSetting.getValue();
      if (compensate && !this.module.isItemUseSlowingFlight()) {
         if (!(event.getPacket() instanceof ServerboundPlayerCommandPacket)
            && !(event.getPacket() instanceof ServerboundPongPacket)) {
            Queue<Packet<?>> packetQueue = this.queuedPackets;
            Packet<?> packetToQueue = event.getPacket();
            packetQueue.add(packetToQueue);
            event.cancel();
         }
      }
   }

   @Override
   public void handleMovement(LocalPlayerMoveEvent event) {
      Boolean packetMode = this.module.packetSetting.getValue();
      if (packetMode) {
         if (this.diagonalPacketPending) {
            Vec3 bounceTarget = this.getBounceTarget();
            Vec3 currentPosition = ClientAccess.oxygenMinecraft.player.position();

            float targetDistance = Vec3Utils.horizontalDistance(bounceTarget, currentPosition);

            float clampedDistance = Mth.clamp(targetDistance, 0.0F, 0.1F);
            double distanceAsDouble = clampedDistance;

            if (distanceAsDouble < 0.1D) {
               this.diagonalPacketPending = false;
               event.setHorizontalVelocity(0.0D, 0.0D);
               LocalPlayer playerToPosition = ClientAccess.oxygenMinecraft.player;
               double targetX = bounceTarget.x;
               double currentHeight = ClientAccess.oxygenMinecraft.player.getY();
               double targetZ = bounceTarget.z;
               playerToPosition.setPos(targetX, currentHeight, targetZ);
            } else {
               Vec3 playerPosition = ClientAccess.oxygenMinecraft.player.position();
               Vec3 targetDelta = bounceTarget.subtract(playerPosition);
               Vec3 targetDirection = targetDelta.normalize();
               Vec3 step = targetDirection.scale(0.11D);
               event.setHorizontalVelocity(0.0D, 0.0D);
               double stepZ = step.z;
               double stepX = step.x;
               event.setHorizontalVelocity(stepX, stepZ);
            }
         } else {
            if (ClientContext.serverStateManager.hasElapsedSinceSetback(200L)) {
               if (!PlayerStateUtils.isHungerLimited()) {
                  if (PlayerStateUtils.isFallFlying()) {
                     double displaySpeed = ClientContext.movementSpeedTracker.getDisplaySpeed();
                     if (ClientAccess.oxygenMinecraft.player.onGround()) {
                        Integer maximumBoost = this.module.maxBoostSetting.getValue();
                        if (displaySpeed < maximumBoost.intValue()) {
                           if (displaySpeed >= 97.0D) {
                              event.setY(0.0D);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   public void handlePlayerTick(LocalPlayerTickEvent event) {
      boolean canProcessPackets = !this.isObstaclePasserActive() || this.queuedPackets.isEmpty();
      if (canProcessPackets && !this.diagonalPacketPending) {

         if (!this.module.isItemUseSlowingFlight()) {
            Boolean packetMode = this.module.packetSetting.getValue();
            if (packetMode) {
               Boolean diagonal = this.module.diagonalSetting.getValue();
               if (diagonal) {
                  float playerYaw = ClientAccess.oxygenMinecraft.player.getYRot();

                  float yawSteps = (playerYaw + 1.0F) / FORTY_FIVE_DEGREES;

                  float diagonalYaw = Math.round(yawSteps) * FORTY_FIVE_DEGREES;

                  if (diagonalYaw % NINETY_DEGREES == 0.0F) {
                     diagonalYaw += FORTY_FIVE_DEGREES;
                  }

                  ClientAccess.oxygenMinecraft.player.setYRot(diagonalYaw);
               }
            }

            if (ClientAccess.oxygenMinecraft.player.isFallFlying()) {
               ClientAccess.oxygenMinecraft.player.avatarState().walkDist = 0.0F;
            }

            if (!PlayerStateUtils.isInLiquid(ClientAccess.oxygenMinecraft.player)) {
               if (!PlayerStateUtils.isInCobweb(ClientAccess.oxygenMinecraft.player)) {
                  Boolean compensate = this.module.compensateSetting.getValue();
                  if (compensate) {
                     if (this.bounceCooldownTicks == 0) {
                        this.flushQueuedPackets();
                     }
                  } else {
                     if (!this.queuedPackets.isEmpty()) {
                        this.flushQueuedPackets();
                     }
                  }

                  return;
               }
            }

            this.flushQueuedPackets();
         }
      } else {
         this.flushQueuedPackets();
      }
   }

   @Override
   public void handleClientTick(MinecraftRunTickEvent event) {
      if (!this.isWorldUnavailable()) {
         LocalPlayer player = ClientAccess.oxygenMinecraft.player;
         if (!player.isFallFlying()) {
            if (this.normalFlightRetryTimer.hasElapsedAndReset(10L) && this.bounceInputTicks >= 4) {
               this.module.tryStartNormalFlight();
            }
         }
      }
   }

   @Override
   public void handleTravelRotation(LivingEntityRotationEvent event) {
      if (this.canApplyBounce()) {
         if (!this.isObstaclePasserActive()
            && !this.diagonalPacketPending) {
            Boolean pitchLocked = this.module.pitchLockSetting.getValue();
            if (pitchLocked) {

               if (!this.module.isItemUseSlowingFlight()) {
                  if (this.module.autoPitchSetting.getValue() && !event.isJump()) {
                     this.automaticPitch = ClientAccess.oxygenMinecraft.player.getDeltaMovement().y > -0.2D ? 90.0F : 2.0F;
                  }
                  Float pitchValue = this.getPitch();
                  float configuredPitch = pitchValue;
                  event.setPitch(configuredPitch);
                  event.cancel();
               }
            }

            return;
         }
      }
   }

   @Override
   public void handleSendPosition(LocalPlayerSendPositionEvent event) {
      if (this.diagonalPacketPending) {
         if (event.getStage() != EventStage.Post) {
            Vec3 bounceTarget = this.getBounceTarget();
            float[] targetRotations = RotationManager.getRotationsToPosition(bounceTarget);
            event.setRotation(targetRotations);
         }
      } else {
         cooldownUpdate:
         if (event.getStage() == EventStage.Pre) {
            double deltaX = ClientAccess.oxygenMinecraft.player.getX() - ClientAccess.oxygenMinecraft.player.xo;

            double deltaY = ClientAccess.oxygenMinecraft.player.getY() - ClientAccess.oxygenMinecraft.player.yo;

            double deltaZ = ClientAccess.oxygenMinecraft.player.getZ() - ClientAccess.oxygenMinecraft.player.zo;

            Vec3 playerPosition = ClientAccess.oxygenMinecraft.player.position();
            Vec3 projectedPosition = playerPosition.add(deltaX, deltaY, deltaZ);
            ClientLevel collisionLevel = ClientAccess.oxygenMinecraft.level;
            LocalPlayer collisionPlayer = ClientAccess.oxygenMinecraft.player;

            AABB collisionBox = AABB.ofSize(projectedPosition, 0.2D, 0.2D, 0.2D);
            boolean collisionFree = collisionLevel.noBlockCollision(collisionPlayer, collisionBox);
            if (collisionFree) {
               if (!ClientAccess.oxygenMinecraft.player.onGround()) {
                  if (this.bounceCooldownTicks > 0) {
                     this.bounceCooldownTicks--;
                  }
                  break cooldownUpdate;
               }
            }

            this.bounceCooldownTicks = 2;
         }

         if (!this.module.isItemUseSlowingFlight()) {
            if (this.canApplyBounce()) {
               if (!this.isObstaclePasserActive()) {
                  if (event.getStage() != EventStage.Post) {
                     Boolean pitchLock = this.module.pitchLockSetting.getValue();
                     if (pitchLock) {
                        Boolean silent = this.module.silentSetting.getValue();
                        if (silent) {
                           Float configuredPitch = this.getPitch();
                           float pitch = configuredPitch;
                           event.setPitch(pitch);
                        }
                     }

                     return;
                  }
               }
            }
         }
      }
   }

   @Override
   public void handleIncomingPacket(PacketEvent.Receive event) {
      if (!(event.getPacket() instanceof ClientboundPlayerCombatKillPacket)) {
         if (!(event.getPacket() instanceof ClientboundPlayerPositionPacket)) {
            return;
         }
      }

      var minecraft = ClientAccess.oxygenMinecraft;
      Runnable flushTask = this::flushQueuedPackets;
      minecraft.execute(flushTask);
   }

   private boolean isObstaclePasserActive() {
      return obstaclePasserModule != null && obstaclePasserModule.isPassingObstacles();
   }

   private float getPitch() {
      return this.module.autoPitchSetting.getValue() ? this.automaticPitch : this.module.pitchSetting.getValue();
   }

   public Vec3 getBounceTarget() {
      Direction openSide = this.getOpenHorizontalSide();
      BlockPos localPosition = PlayerStateUtils.getLocalRoundedBlockPosition();
      if (openSide == null) {
         return Vec3.atBottomCenterOf(localPosition);
      }
      return Vec3.atBottomCenterOf(localPosition.relative(openSide));
   }

   public Direction getOpenHorizontalSide() {
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      BlockPos playerPosition = player.blockPosition();
      int blockedSides = 0;
      Direction lastOpenSide = null;
      Plane horizontal = Plane.HORIZONTAL;
      Iterator<Direction> sides = horizontal.iterator();
      while (sides.hasNext()) {
         Direction side = sides.next();
         ClientLevel level = ClientAccess.oxygenMinecraft.level;
         BlockPos adjacentPosition = playerPosition.relative(side);
         BlockState adjacentState = level.getBlockState(adjacentPosition);
         if (!adjacentState.canBeReplaced()) {
            blockedSides++;
         } else {
            lastOpenSide = side;
         }
      }
      return blockedSides == 0 ? null : lastOpenSide;
   }

   public boolean isDiagonalPacketPending() {
      return this.diagonalPacketPending;
   }

   public static void bindModuleReferences(ModuleRegistry registry) {
      obstaclePasserModule = (ObstaclePasserModule)registry.getModule(ObstaclePasserModule.class);
   }
}
