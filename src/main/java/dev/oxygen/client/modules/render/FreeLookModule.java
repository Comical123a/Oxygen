package dev.oxygen.client.modules.render;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.events.ScreenChangeEvent;
import dev.oxygen.client.events.EventHandler;
import dev.oxygen.client.events.LocalPlayerPreTickEvent;
import dev.oxygen.client.events.MinecraftRunTickEvent;
import dev.oxygen.client.events.MouseHandlerOnScrollEvent;
import dev.oxygen.client.utils.InterpolatedFloat;
import dev.oxygen.client.utils.movement.EntityMotionAccess;
import dev.oxygen.client.render.RenderUtils;
import dev.oxygen.client.render.GameOptionsOverrides;
import dev.oxygen.client.managers.ModuleRegistry;
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.modules.player.FreecamModule;
import dev.oxygen.client.settings.BooleanSetting;
import dev.oxygen.client.settings.Setting;

import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.joml.Vector2f;

public class FreeLookModule extends Module {

   private static FreecamModule freecamModule = (FreecamModule)ClientContext.getModule(FreecamModule.class);
   private final InterpolatedFloat cameraDistanceAnimation;
   private final Vector2f cameraRotation;
   private CameraType cameraType;
   private float cameraDistance;
   public final Setting<Boolean> scrollSetting;

   @Override
   public void onEnable() {
      if (this.isWorldUnavailable()) {
         this.disable();
         return;
      }

      this.cameraDistance = 1e+02F;
      this.cameraDistanceAnimation.setValue(0.0F);
      Options options = ClientAccess.oxygenMinecraft.options;
      CameraType selectedCameraType;
      if (options.getCameraType() == CameraType.FIRST_PERSON) {
         selectedCameraType = CameraType.THIRD_PERSON_BACK;
      } else {
         selectedCameraType = ClientAccess.oxygenMinecraft.options.getCameraType();
      }
      this.cameraType = selectedCameraType;
      GameOptionsOverrides.registerCameraOverride(this);
      Vector2f rotation = this.cameraRotation;
      float yaw = ClientAccess.oxygenMinecraft.player.getYRot();
      float pitch = ClientAccess.oxygenMinecraft.player.getXRot();
      rotation.set(yaw, pitch);
      if (ClientAccess.oxygenMinecraft.player instanceof EntityMotionAccess cameraPlayer) {
         float cameraYaw = this.cameraRotation.x;
         cameraPlayer.setCameraYaw(cameraYaw);
         float cameraPitch = this.cameraRotation.y;
         cameraPlayer.setCameraPitch(cameraPitch);
      }
   }

   @Override
   public void onDisable() {
      GameOptionsOverrides.unregisterCameraOverride(this);
      LocalPlayer yawPlayer = ClientAccess.oxygenMinecraft.player;
      Vector2f yawRotation = this.cameraRotation;
      float yaw = yawRotation.x();
      yawPlayer.setYRot(yaw);
      LocalPlayer previousYawBobPlayer = ClientAccess.oxygenMinecraft.player;
      LocalPlayer yawBobPlayer = ClientAccess.oxygenMinecraft.player;
      LocalPlayer previousYawPlayer = ClientAccess.oxygenMinecraft.player;
      Vector2f previousYawRotation = this.cameraRotation;
      previousYawBobPlayer.yBobO = yawBobPlayer.yBob = previousYawPlayer.yRotO = previousYawRotation.x();
      LocalPlayer pitchPlayer = ClientAccess.oxygenMinecraft.player;
      Vector2f pitchRotation = this.cameraRotation;
      float pitch = pitchRotation.y();
      pitchPlayer.setXRot(pitch);
      LocalPlayer previousPitchBobPlayer = ClientAccess.oxygenMinecraft.player;
      LocalPlayer pitchBobPlayer = ClientAccess.oxygenMinecraft.player;
      LocalPlayer previousPitchPlayer = ClientAccess.oxygenMinecraft.player;
      Vector2f previousPitchRotation = this.cameraRotation;
      previousPitchBobPlayer.xBobO = pitchBobPlayer.xBob = previousPitchPlayer.xRotO = previousPitchRotation.y();
      Camera camera = ClientAccess.oxygenMinecraft.gameRenderer.mainCamera();
      ClientLevel level = ClientAccess.oxygenMinecraft.level;
      LocalPlayer cameraPlayer = ClientAccess.oxygenMinecraft.player;
      camera.setLevel(level);
      camera.setEntity(cameraPlayer);
   }

   public float getCameraDistanceOffset() {
      float offset = this.cameraDistanceAnimation.getValue();
      return offset / 1e+01F;
   }

   public boolean isScrollEnabled() {
      return this.isToggled() && this.scrollSetting.getValue();
   }

   @EventHandler(priority = -200)
   private void onLocalPlayerPreTick(LocalPlayerPreTickEvent event) {
      FreecamModule freecam = freecamModule;
      if (freecam.isToggled()) {
         return;
      }
      Options options = ClientAccess.oxygenMinecraft.options;
      CameraType selectedCameraType = this.cameraType;
      options.setCameraType(selectedCameraType);
      Minecraft minecraft = ClientAccess.oxygenMinecraft;
      LocalPlayer pickPlayer = ClientAccess.oxygenMinecraft.player;
      double range = ClientAccess.oxygenMinecraft.player.blockInteractionRange();
      float partialTick = RenderUtils.getPartialTick();
      minecraft.hitResult = pickPlayer.pick(range, partialTick, false);
   }

   @EventHandler
   private void onMouseHandlerOnScrollEvent(MouseHandlerOnScrollEvent event) {
      Boolean enabled = this.scrollSetting.getValue();
      if (enabled) {
         float previousDistance = this.cameraDistance;
         float scrollDelta = (float)event.getVerticalOffset() * this.cameraDistance;
         this.cameraDistance = previousDistance - scrollDelta * 0.08F;
         float distance = this.cameraDistance;
         this.cameraDistance = Mth.clamp(distance, 1.0F, 2e+02F);
         event.cancel();
      }
   }

   @EventHandler
   private void onMinecraftSetScreenEvent(
      ScreenChangeEvent.Before event
   ) {
      if (event.getNewScreen() instanceof LevelLoadingScreen) {
         this.disable();
      }
   }

   @EventHandler(priority = 200)
   private void onMinecraftRunTickEvent(MinecraftRunTickEvent event) {
      if (this.isWorldUnavailable()) {
         return;
      }
      InterpolatedFloat targetAnimation = this.cameraDistanceAnimation;
      float distance = this.cameraDistance;
      float target = distance - 1e+02F;
      targetAnimation.setTarget(target);
      this.cameraDistanceAnimation.updateAndGet();
   }

   public Vector2f getCameraRotation() {
      return this.cameraRotation;
   }

   public static void bindReferencedModules(ModuleRegistry registry) {
      freecamModule = (FreecamModule)registry.getModule(
         FreecamModule.class
      );
   }

   public FreeLookModule() {
      super("FreeLook", "Allows you to rotate your 3rd person camera without rotating your player.", ModuleCategory.RENDER, new String[0]);
      this.cameraDistanceAnimation = new InterpolatedFloat(2.0F, true);
      this.cameraRotation = new Vector2f();
      Boolean scrollDefault = false;
      String scrollName = new String("Scroll");
      BooleanSetting scroll = new BooleanSetting(scrollName, scrollDefault);
      this.scrollSetting = this.add(scroll);
   }

}
