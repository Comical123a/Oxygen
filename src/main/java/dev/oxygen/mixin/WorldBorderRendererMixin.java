package dev.oxygen.mixin;

import dev.oxygen.client.ClientContext;
import dev.oxygen.client.modules.render.NoRenderModule;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.renderer.WorldBorderRenderer;
import net.minecraft.client.renderer.state.level.WorldBorderRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldBorderRenderer.class)
public class WorldBorderRendererMixin {
   private static final NoRenderModule noRenderModule = ClientContext.getModule(NoRenderModule.class);

   @Inject(method = "render", at = @At("HEAD"), cancellable = true)
   private void suppressWorldBorder(
      WorldBorderRenderState borderState, RenderPass pass, Vec3 cameraPosition, double ignoredRenderDouble, CallbackInfo callback
   ) {
      if (noRenderModule.isToggled()
         && noRenderModule.worldBorderSetting.getValue()) {
         callback.cancel();
      }
   }
}
