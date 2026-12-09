package dev.oxygen.client.modules.movement;


import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.events.EventHandler;
import dev.oxygen.client.events.LocalPlayerMoveEvent;
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.settings.BooleanSetting;
import dev.oxygen.client.settings.NumberSetting;
import dev.oxygen.client.settings.Setting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;

public class FasterElytraFlyModule extends Module {
   private final Setting<Double> startSpeedSetting;
   private final Setting<Double> horizontalSpeedSetting;
   private final Setting<Double> accelerationPlateauSetting;
   private final Setting<Double> accelerationStepSetting;
   private final Setting<Double> verticalStartSpeedSetting;
   private final Setting<Double> verticalSpeedSetting;
   private final Setting<Double> verticalAccelerationPlateauSetting;
   private final Setting<Double> verticalAccelerationStepSetting;
   private final Setting<Integer> accelerationDelaySetting;
   private final Setting<Double> fallMultiplierSetting;
   private final Setting<Boolean> accelerateUpwardSetting;
   private double acceleration;
   private double verticalAcceleration;
   private double velX;
   private double velY;
   private double velZ;
   private Vec3 forward;
   private Vec3 right;
   private boolean atMaxSpeed;
   private boolean atMaxVerticalSpeed;
   private int accelerationDelayTicks;
   private int verticalAccelerationDelayTicks;
   private Vec3 lastGlidePos;
   private double lastGlideIntendedSpeed;

   public FasterElytraFlyModule() {
      super("FasterElytraFly", "Makes you fly even faster", ModuleCategory.MOVEMENT, new String[0]);
      this.startSpeedSetting = this.add(new NumberSetting<>("MinimumHorizontalSpeed", 2.999, 0.0, 1000.0));
      this.horizontalSpeedSetting = this.add(new NumberSetting<>("MaximumHorizontalSpeed", 14.999, 0.0, 1000.0));
      this.accelerationPlateauSetting = this.add(new NumberSetting<>("HorizontalAccelerationPlateau", 14.999, 0.01, 1000.0));
      this.accelerationStepSetting = this.add(new NumberSetting<>("HorizontalAccelerationStep", 0.3, 0.01, 5.0));
      this.verticalStartSpeedSetting = this.add(new NumberSetting<>("MinimumVerticalSpeed", 5.999, 0.0, 1000.0));
      this.verticalSpeedSetting = this.add(new NumberSetting<>("MaximumVerticalSpeed", 5.999, 0.0, 1000.0));
      this.verticalAccelerationPlateauSetting = this.add(new NumberSetting<>("VerticalAccelerationPlateau", 29.999, 0.01, 1000.0));
      this.verticalAccelerationStepSetting = this.add(new NumberSetting<>("VerticalAccelerationStep", 1.0, 0.01, 5.0));
      this.accelerationDelaySetting = this.add(new NumberSetting<>("AccelerationDelay", 1, 0, 100));
      this.fallMultiplierSetting = this.add(new NumberSetting<>("FallMultiplier", 0.0, 0.0, 100.0));
      this.accelerateUpwardSetting = this.add(new BooleanSetting("AccelerateUpward", false));
   }

   @Override
   public void onEnable() {
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      double currentHorizontalSpeed = player != null
         ? Math.hypot(player.getDeltaMovement().x, player.getDeltaMovement().z)
         : 0.0;
      this.acceleration = Math.max(
         this.startSpeedSetting.getValue(),
         Math.min(currentHorizontalSpeed, this.horizontalSpeedSetting.getValue())
      );
      this.atMaxSpeed = this.acceleration >= this.horizontalSpeedSetting.getValue();
      this.resetVerticalAcceleration();
      this.accelerationDelayTicks = 0;
      this.verticalAccelerationDelayTicks = 0;
      this.lastGlidePos = null;
      this.lastGlideIntendedSpeed = 0.0;
   }

   @Override
   public void onDisable() {
      this.lastGlidePos = null;
      this.lastGlideIntendedSpeed = 0.0;
   }

   @EventHandler
   private void onLocalPlayerMoveEvent(LocalPlayerMoveEvent event) {
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      if (player == null || ClientAccess.oxygenMinecraft.level == null) return;

      if (!player.getItemBySlot(EquipmentSlot.CHEST).has(DataComponents.GLIDER)) return;

      if (!player.isFallFlying()) {
         this.lastGlidePos = null;
         this.lastGlideIntendedSpeed = 0.0;
         return;
      }

      this.velX = 0.0;
      this.velZ = 0.0;
      this.velY = event.getY();

      float yaw = player.getYRot();
      this.forward = Vec3.directionFromRotation(0.0F, yaw).scale(0.1);
      this.right = Vec3.directionFromRotation(0.0F, yaw + 90.0F).scale(0.1);

      this.handleFallMultiplier();
      this.resetRampOnCollision(player);
      this.handleAcceleration();
      this.handleHorizontalSpeed();
      this.handleVerticalAcceleration();
      this.handleVerticalSpeed();

      event.setVelocity(new Vec3(this.velX, this.velY, this.velZ));

      this.lastGlidePos = player.position();
      this.lastGlideIntendedSpeed = Math.hypot(this.velX, this.velZ);
   }

   private void handleHorizontalSpeed() {
      boolean movingForward = false;
      boolean movingSideways = false;

      if (ClientAccess.oxygenMinecraft.options.keyUp.isDown()) {
         this.velX += this.forward.x * this.acceleration * 10.0;
         this.velZ += this.forward.z * this.acceleration * 10.0;
         movingForward = true;
      } else if (ClientAccess.oxygenMinecraft.options.keyDown.isDown()) {
         this.velX -= this.forward.x * this.acceleration * 10.0;
         this.velZ -= this.forward.z * this.acceleration * 10.0;
         movingForward = true;
      }

      if (ClientAccess.oxygenMinecraft.options.keyRight.isDown()) {
         this.velX += this.right.x * this.acceleration * 10.0;
         this.velZ += this.right.z * this.acceleration * 10.0;
         movingSideways = true;
      } else if (ClientAccess.oxygenMinecraft.options.keyLeft.isDown()) {
         this.velX -= this.right.x * this.acceleration * 10.0;
         this.velZ -= this.right.z * this.acceleration * 10.0;
         movingSideways = true;
      }

      if (movingForward && movingSideways) {
         double diagonal = 1.0 / Math.sqrt(2.0);
         this.velX *= diagonal;
         this.velZ *= diagonal;
      }
   }

   private void handleVerticalSpeed() {
      if (ClientAccess.oxygenMinecraft.options.keyJump.isDown()) {
         this.velY += 0.5 * this.verticalAcceleration;
      } else if (ClientAccess.oxygenMinecraft.options.keyShift.isDown()) {
         this.velY -= 0.5 * this.verticalAcceleration;
      }
   }

   private void handleFallMultiplier() {
      if (this.velY < 0.0) {
         this.velY *= this.fallMultiplierSetting.getValue();
      } else if (this.velY > 0.0) {
         this.velY = 0.0;
      }
   }

   private boolean isMovementKeyPressed() {
      return ClientAccess.oxygenMinecraft.options.keyUp.isDown()
         || ClientAccess.oxygenMinecraft.options.keyDown.isDown()
         || ClientAccess.oxygenMinecraft.options.keyLeft.isDown()
         || ClientAccess.oxygenMinecraft.options.keyRight.isDown();
   }

   private void resetRampOnCollision(LocalPlayer player) {
      if (this.lastGlidePos == null) return;
      if (!player.horizontalCollision) return;
      if (this.lastGlideIntendedSpeed < 1.0E-3) return;

      Vec3 now = player.position();
      double moved = Math.hypot(now.x - this.lastGlidePos.x, now.z - this.lastGlidePos.z);
      if (moved >= this.lastGlideIntendedSpeed - 1.0E-3) return;

      double kept = Math.max(this.startSpeedSetting.getValue(), moved);
      if (kept < this.acceleration) this.acceleration = kept;
      this.atMaxSpeed = this.acceleration >= this.horizontalSpeedSetting.getValue();
      this.accelerationDelayTicks = 0;
   }

   private void handleAcceleration() {
      if (!this.isMovementKeyPressed()) {
         this.resetHorizontalAcceleration();
         return;
      }

      if (this.atMaxSpeed) return;

      if (this.accelerationDelayTicks < this.accelerationDelaySetting.getValue()) {
         this.accelerationDelayTicks++;
         return;
      }

      this.acceleration = nextSpeedFor(
         this.acceleration,
         this.accelerationStepSetting.getValue(),
         this.accelerationPlateauSetting.getValue(),
         this.horizontalSpeedSetting.getValue()
      );

      if (this.acceleration >= this.horizontalSpeedSetting.getValue()) {
         this.atMaxSpeed = true;
      }
   }

   private static double curveGain(double currentSpeed, double step, double plateau) {
      if (plateau <= 0.0) return 0.0;
      double remainingToPlateau = Math.max(0.0, plateau - currentSpeed);
      return step * (remainingToPlateau / plateau);
   }

   private static double nextSpeedFor(double currentSpeed, double step, double plateau, double cap) {
      return Math.min(currentSpeed + curveGain(currentSpeed, step, plateau), cap);
   }

   private void resetVerticalAcceleration() {
      this.atMaxVerticalSpeed = false;
      this.verticalAccelerationDelayTicks = 0;
      this.verticalAcceleration = this.verticalStartSpeedSetting.getValue();
   }

   private void resetHorizontalAcceleration() {
      this.atMaxSpeed = false;
      this.accelerationDelayTicks = 0;
      this.acceleration = this.startSpeedSetting.getValue();
   }

   private void handleVerticalAcceleration() {
      boolean movingUp = ClientAccess.oxygenMinecraft.options.keyJump.isDown();
      boolean movingDown = ClientAccess.oxygenMinecraft.options.keyShift.isDown();

      if (!movingUp && !movingDown) {
         this.resetVerticalAcceleration();
         return;
      }

      if (movingUp && !this.accelerateUpwardSetting.getValue()) {
         this.resetVerticalAcceleration();
         return;
      }

      if (this.atMaxVerticalSpeed) return;

      if (this.verticalAccelerationDelayTicks < this.accelerationDelaySetting.getValue()) {
         this.verticalAccelerationDelayTicks++;
         return;
      }

      this.verticalAcceleration = nextSpeedFor(
         this.verticalAcceleration,
         this.verticalAccelerationStepSetting.getValue(),
         this.verticalAccelerationPlateauSetting.getValue(),
         this.verticalSpeedSetting.getValue()
      );

      if (this.verticalAcceleration >= this.verticalSpeedSetting.getValue()) {
         this.atMaxVerticalSpeed = true;
      }
   }
}
