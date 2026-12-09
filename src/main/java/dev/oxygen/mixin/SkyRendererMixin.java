package dev.oxygen.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.commands.RenderPass;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.render.RenderTargetUtils;
import dev.oxygen.client.render.MaskShaderRenderer;
import dev.oxygen.client.render.RenderUtils;
import dev.oxygen.client.modules.render.NoRenderModule;
import dev.oxygen.client.modules.render.SkyboxModule;
import java.awt.Color;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.dimension.DimensionType.Skybox;
import org.joml.Vector4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
   private static final SkyboxModule skyboxModule = ClientContext.getModule(SkyboxModule.class);
   private static final NoRenderModule noRenderModule = ClientContext.getModule(NoRenderModule.class);
   @Unique
   private static boolean hook = false;

   @ModifyExpressionValue(
      method = "extractRenderState",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;skybox()Lnet/minecraft/world/level/dimension/DimensionType$Skybox;")
   )
   private Skybox overrideDimensionSkybox(Skybox originalSkybox) {
      if (skyboxModule.isToggled()
         && skyboxModule.isCurrentDimensionEnabled()) {
         return switch (skyboxModule.typeSetting.getValue()) {
            case NONE -> originalSkybox;
            case OVERWORLD -> Skybox.OVERWORLD;
            case FLAT -> Skybox.NONE;
            case END -> Skybox.END;
            default -> throw new MatchException(null, null);
         };
      } else {
         return originalSkybox;
      }
   }

   @Inject(method = "extractRenderState", at = @At("TAIL"))
   private void overrideSkyRenderState(
      ClientLevel level, float partialTick, Camera camera, SkyRenderState renderState, CallbackInfo callback
   ) {
      if (skyboxModule.isToggled()
         && skyboxModule.isCurrentDimensionEnabled()) {
         // 26.3: SkyRenderState#skyColor is a Vector3fc of unit RGB components instead of a packed color.
         Color skyColor = skyboxModule.skySetting.getValue();
         renderState.skyColor = new Vector3f(skyColor.getRed(), skyColor.getGreen(), skyColor.getBlue()).div(255.0F);
         if (skyboxModule.typeSetting.getValue()
            == SkyboxModule.SkyType.FLAT) {
            renderState.shouldRenderDarkDisc = false;
         }
      }
   }

   @Inject(method = "renderSun", at = @At("HEAD"), cancellable = true)
   private void hideSun(RenderPass pass, float brightness, PoseStack poses, CallbackInfo callback) {
      if (noRenderModule.shouldHideCelestialBodies()) {
         callback.cancel();
      }
   }

   @Inject(method = "renderMoon", at = @At("HEAD"), cancellable = true)
   private void hideMoon(RenderPass pass, MoonPhase phase, float brightness, PoseStack poses, CallbackInfo callback) {
      if (noRenderModule.shouldHideCelestialBodies()) {
         callback.cancel();
      }
   }

   @Inject(method = "renderStars", at = @At("HEAD"), cancellable = true)
   private void hideStars(RenderPass pass, float brightness, PoseStack poses, CallbackInfo callback) {
      if (noRenderModule.shouldHideStars()) {
         callback.cancel();
      }
   }

   @Inject(method = "renderStars", at = @At("TAIL"))
   private void renderFancyStarBloom(
      RenderPass pass, float brightness, PoseStack poses, CallbackInfo callback
   ) {
      if (skyboxModule.isToggled()
         && skyboxModule.fancyStarsSetting.getValue()) {
         if (!hook) {
            this.renderStarsToBloomMask(pass, brightness, poses);
         }
      }
   }

   @ModifyArgs(
      method = "renderStars",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/DynamicGpuData;writeTransform(Lorg/joml/Matrix4f;Lorg/joml/Vector4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"
      )
   )
   public void overrideStarTint(Args arguments) {
      if (skyboxModule.isToggled()
         && skyboxModule.fancyStarsSetting.getValue()) {
         Color starColor = skyboxModule.starsColorSetting.getValue();
         float originalAlpha = arguments.<Vector4f>get(1).w();
         arguments.set(1, new Vector4f(starColor.getRed() / 255.0F, starColor.getGreen() / 255.0F, starColor.getBlue() / 255.0F, originalAlpha));
      }
   }

   @Unique
   private void renderStarsToBloomMask(RenderPass pass, float brightness, PoseStack poses) {
      RenderTarget previousTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      RenderUtils.clearColor(
         MaskShaderRenderer.MASK_TARGET,
         skyboxModule.starsColorSetting.getValue()
      );
      RenderUtils.clearDepth(
         MaskShaderRenderer.MASK_TARGET
      );
      RenderTargetUtils.setMainRenderTarget(
         MaskShaderRenderer.MASK_TARGET
      );
      hook = true;
      this.renderStars(pass, brightness, poses);
      hook = false;
      RenderTargetUtils.setMainRenderTarget(previousTarget);
      MaskShaderRenderer.setParameters(4.0F, 1.5F, 1.0F, 2.0F);
      MaskShaderRenderer.renderEffect("bloom_mask");
   }

   @Shadow
   private void renderStars(RenderPass pass, float brightness, PoseStack poses) {
   }
}
