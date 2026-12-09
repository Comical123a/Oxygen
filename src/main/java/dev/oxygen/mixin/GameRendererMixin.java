package dev.oxygen.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.gui.screens.ClientScreen;
import dev.oxygen.client.render.GuiDrawUtils;
import dev.oxygen.client.managers.ShaderRegistry;
import dev.oxygen.client.render.RenderUtils;
import dev.oxygen.client.events.HudRenderEvent;
import dev.oxygen.client.render.GuiProjectionUtils;
import dev.oxygen.client.render.GuiRenderCapture;
import dev.oxygen.client.render.OxygenBufferSource;
import dev.oxygen.client.modules.player.FreecamModule;
import dev.oxygen.client.modules.client.HUDModule;
import dev.oxygen.client.modules.player.NameProtectModule;
import dev.oxygen.client.modules.render.NoBobModule;
import dev.oxygen.client.modules.render.NoRenderModule;
import dev.oxygen.client.modules.render.ShaderModule;
import dev.oxygen.client.modules.render.ViewModelModule;
import dev.oxygen.client.modules.render.ZoomModule;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.fog.FogRenderer.FogMode;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
   private static ZoomModule zoom = ClientContext.getModule(ZoomModule.class);
   private static NoRenderModule noRenderModule = ClientContext.getModule(NoRenderModule.class);
   private static ShaderModule shader = ClientContext.getModule(ShaderModule.class);
   private static FreecamModule freecam = ClientContext.getModule(FreecamModule.class);
   private static ViewModelModule viewmodel = ClientContext.getModule(ViewModelModule.class);
   private static NoBobModule noBob = ClientContext.getModule(NoBobModule.class);
   private static HUDModule hud = ClientContext.getModule(HUDModule.class);
   @Final
   @Shadow
   private Minecraft minecraft;
   @Shadow
   @Final
   public GuiRenderer guiRenderer;
   @Shadow
   @Final
   public FogRenderer fogRenderer;
   @Shadow
   @Final
   private ProjectionMatrixBuffer hud3dProjectionMatrixBuffer;

   @ModifyExpressionValue(method = "bobView", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(D)F"))
   private float invertViewBobSine(float originalSine) {
      return RenderUtils.isInverseViewBobbing() ? -originalSine : originalSine;
   }

   @ModifyExpressionValue(method = "bobView", at = @At(value = "INVOKE", target = "Ljava/lang/Math;abs(F)F"))
   private float invertViewBobMagnitude(float originalMagnitude) {
      return RenderUtils.isInverseViewBobbing() ? -originalMagnitude : originalMagnitude;
   }

   @Inject(method = "<init>", at = @At("RETURN"))
   public void initializeShaderRegistry(
      Minecraft client, FirstPersonHandsAndItemsRenderer handRenderer,
      net.minecraft.client.resources.model.ModelManager modelManager,
      net.minecraft.client.renderer.item.ItemModelResolver itemModelResolver,
      CallbackInfo callback
   ) {
      ClientContext.shaderRegistry = new ShaderRegistry();
   }

   @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
   private void suppressHurtCamera(
      CameraRenderState cameraState, PoseStack poses, CallbackInfo callback
   ) {
      if (noRenderModule.isToggled() && noRenderModule.hurtCamSetting.getValue()) {
         callback.cancel();
      }
   }

   @Inject(method = "displayItemActivation", at = @At("HEAD"), cancellable = true)
   private void suppressTotemActivation(ItemStack stack, CallbackInfo callback) {
      if (stack.getItem() == Items.TOTEM_OF_UNDYING && noRenderModule.isToggled() && noRenderModule.totemOverlaySetting.getValue()) {
         callback.cancel();
      }
   }

   @Inject(method = "renderLevel", at = @At("HEAD"))
   private void captureWorldProjectionMatrix(CallbackInfo callback) {
      CameraRenderState cameraState = this.minecraft.gameRenderer
         .gameRenderState().levelRenderState.cameraRenderState;
      if (cameraState != null) {
         RenderUtils.WORLD_PROJECTION_MATRIX.set(cameraState.projectionMatrix);
      }
   }

   @WrapWithCondition(method = "bobView", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
   private boolean applyNoBobTranslation(
      PoseStack poseStack, float x, float y, float z
   ) {
      if (!noBob.isToggled()) {
         return true;
      }

      float multiplier = noBob.multiplierSetting.getValue();
      if (multiplier == 0.0F) {
         return true;
      }

      poseStack.translate(x * multiplier, y * multiplier, z * multiplier);
      return false;
   }

   @ModifyReturnValue(method = "getFov", at = @At(value = "RETURN", ordinal = 1))
   private float applyZoomAndViewModelFov(
      float originalFov, @Local(argsOnly = true) boolean useFovSetting
   ) {
      if (useFovSetting) {
         return originalFov;
      }

      float zoomScale = 1.0F - zoom.getZoomBlend();
      return viewmodel.isToggled() && viewmodel.viewModelFovSetting.getValue()
         ? (viewmodel.fovAmountSetting.getValue()).intValue() * zoomScale
         : originalFov * zoomScale;
   }

   @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
   private void prepareHandRendering(
      CameraRenderState cameraState, PlayerRenderState playerState, GpuTextureView depthTexture,
      CallbackInfo callback
   ) {
      if (shader.isToggled() && shader.handsSetting.getValue()) {
         callback.cancel();
         return;
      }
      if (freecam.shouldHideHands()) {
         callback.cancel();
         return;
      }
      RenderUtils.setRenderColor(
         1.0F,
         1.0F,
         1.0F,
         noRenderModule.getHandOpacity()
      );
   }

   @Inject(method = "renderItemInHand", at = @At("RETURN"))
   private void restoreHandRendering(
      CameraRenderState cameraState, PlayerRenderState playerState, GpuTextureView depthTexture,
      CallbackInfo callback
   ) {
      RenderUtils.setRenderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   @ModifyExpressionValue(
      method = "render3dHud",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lnet/minecraft/client/renderer/Projection;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"
      )
   )
   private GpuBufferSlice applyLighterHandProjection(GpuBufferSlice original) {
      if (viewmodel.isToggled() && viewmodel.lighterSetting.getValue()) {
         float handYaw = -95.0F;
         float handPitch = 45.0F;
         Quaternionf handRotation = new Quaternionf()
            .rotationYXZ(
               (float)Math.toRadians(180.0F - handYaw),
               (float)Math.toRadians(-handPitch),
               0.0F
            )
            .conjugate();
         return this.hud3dProjectionMatrixBuffer.getBuffer(new Matrix4f().rotation(handRotation));
      }
      return original;
   }

   @WrapWithCondition(
      method = "render3dHud",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/ScreenEffectRenderer;submit(FLnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/CameraRenderState;Z)V"
      )
   )
   private boolean shouldRenderScreenEffects(
      ScreenEffectRenderer renderer, float partialTick, SubmitNodeCollector collector,
      PlayerRenderState playerState, CameraRenderState cameraState, boolean hudHidden
   ) {
      return !ClientContext.shaderRegistry.renderingIntoTarget;
   }

   @Inject(
      method = "render",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V", shift = Shift.BEFORE)
   )
   private void renderClientHudBeforeGui(CallbackInfo callback) {
      GuiGraphicsExtractor graphics = GuiRenderCapture.get();
      if (graphics == null || ClientAccess.oxygenMinecraft.level == null) {
         return;
      }
      if (!ClientAccess.oxygenMinecraft.debugEntries.isOverlayVisible()) {
         GuiProjectionUtils.beginGuiProjection();
         PoseStack poses = GuiProjectionUtils.toPoseStack(graphics);
         HudRenderEvent.Before event = HudRenderEvent.Before.create(
            poses, graphics, RenderUtils.getPartialTick()
         );
         ClientAccess.eventBus.post(event);
         GuiDrawUtils.flush();
         GuiProjectionUtils.restoreProjection();
      }
      if (this.minecraft.gui.screen() != null) {
         RenderUtils.clearDepth(this.minecraft.gameRenderer.mainRenderTarget());
         this.renderClientHud(graphics, true);
      }
   }

   @Inject(
      method = "render",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V", shift = Shift.AFTER)
   )
   private void renderClientHudWithoutScreen(CallbackInfo callback) {
      ClientScreen.renderPendingScreen();
      GuiGraphicsExtractor graphics = GuiRenderCapture.get();
      if (graphics == null || ClientAccess.oxygenMinecraft.level == null) {
         return;
      }
      if (this.minecraft.gui.screen() == null) {
         RenderUtils.clearDepth(this.minecraft.gameRenderer.mainRenderTarget());
         this.renderClientHud(graphics, true);
      }
   }

   @Inject(method = "render", at = @At("HEAD"))
   private void updateFrameTimingAndChatHeight(CallbackInfo callback) {
      OxygenBufferSource.endFrameAll();
      hud.updateChatInputHeight(
         ClientAccess.oxygenMinecraft.gui.screen() instanceof ChatScreen
            ? 12.0F
            : 0.0F
      );
      ClientContext.frameTiming.recordFrame();
   }

   @Unique
   public void renderClientHud(GuiGraphicsExtractor graphics, boolean manageProjection) {
      if (ClientAccess.oxygenMinecraft.level == null) {
         return;
      }
      boolean nameReplacementWasBypassed = NameProtectModule.replacementBypassed;
      if (nameReplacementWasBypassed) {
         NameProtectModule.replacementBypassed = false;
      }

      if (manageProjection) {
         GuiProjectionUtils.beginGuiProjection();
      }

      PoseStack poses = GuiProjectionUtils.toPoseStack(graphics);
      if (!false
         && !ClientAccess.oxygenMinecraft.debugEntries.isOverlayVisible()) {
         HudRenderEvent hudEvent = HudRenderEvent.create(
            poses, graphics, RenderUtils.getPartialTick()
         );
         ClientAccess.eventBus
            .post(hudEvent);
      }

      HudRenderEvent.Unconditional unconditionalEvent = HudRenderEvent.Unconditional.create(
         poses, graphics, RenderUtils.getPartialTick()
      );
      ClientAccess.eventBus
         .post(unconditionalEvent);
      GuiDrawUtils.flush();
      if (manageProjection) {
         GuiProjectionUtils.restoreProjection();
      }

      if (nameReplacementWasBypassed) {
         NameProtectModule.replacementBypassed = true;
      }
   }
}
