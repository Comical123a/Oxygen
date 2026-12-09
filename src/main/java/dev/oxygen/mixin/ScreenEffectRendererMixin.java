package dev.oxygen.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.modules.player.FreecamModule;
import dev.oxygen.client.modules.render.NoRenderModule;
import net.minecraft.client.Minecraft;
import dev.oxygen.client.render.OxygenBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
   private static final NoRenderModule noRenderModule = ClientContext.getModule(NoRenderModule.class);
   private static final FreecamModule freecamModule = ClientContext.getModule(FreecamModule.class);

   @Inject(method = "renderFire", at = @At("HEAD"), cancellable = true)
   private static void suppressFireOverlay(
      PoseStack poses, OxygenBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo callback
   ) {
      if (noRenderModule.isToggled()
         && noRenderModule.fireSetting.getValue()) {
         callback.cancel();
      }
   }

   @Inject(method = "renderWater", at = @At("HEAD"), cancellable = true)
   private static void suppressWaterOverlay(
      Minecraft client, PoseStack poses, OxygenBufferSource buffers, CallbackInfo callback
   ) {
      if (noRenderModule.isToggled()
         && noRenderModule.blindnessSetting.getValue()) {
         callback.cancel();
      }
   }

   @Inject(method = "renderTex", at = @At("HEAD"), cancellable = true)
   private static void suppressTextureOverlay(
      TextureAtlasSprite sprite, PoseStack poses, OxygenBufferSource buffers, CallbackInfo callback
   ) {
      if (noRenderModule.isToggled()
            && noRenderModule.blindnessSetting.getValue()
         || freecamModule.isToggled()) {
         callback.cancel();
      }
   }
}
