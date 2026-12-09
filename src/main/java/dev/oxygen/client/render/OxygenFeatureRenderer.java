package dev.oxygen.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.oxygen.client.ClientAccess;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;

/**
 * 26.3 moved feature rendering from an instance method to
 * {@code FeatureRenderDispatcher.prepareFrame(storage)} + a static
 * {@code renderAllFeatures(RenderPass, PreparedFrame)}. This bridges Oxygen's immediate custom render
 * paths (chams, name tags, shader passes) onto the new API.
 */
public final class OxygenFeatureRenderer {
   private OxygenFeatureRenderer() {
   }

   public static void render(FeatureRenderDispatcher dispatcher, SubmitNodeStorage storage) {
      if (storage.getSubmitsPerOrder().isEmpty()) {
         return;
      }

      try (FeatureRenderDispatcher.PreparedFrame frame = dispatcher.prepareFrame(storage)) {
         try (RenderPass pass = createMainPass("Oxygen feature rendering")) {
            FeatureRenderDispatcher.renderAllFeatures(pass, frame);
         }
      } finally {
         storage.getSubmitsPerOrder().clear();
      }
   }

   public static RenderPass createMainPass(String label) {
      RenderTarget target = ClientAccess.oxygenMinecraft.gameRenderer.mainRenderTarget();
      GpuTextureView colorView = target.getColorTextureView();
      GpuTextureView depthView = target.getDepthTextureView();
      return depthView != null
         ? RenderSystem.getDevice().createCommandEncoder().createRenderPass(
            () -> label, colorView, Optional.empty(), depthView, OptionalDouble.empty()
         )
         : RenderSystem.getDevice().createCommandEncoder().createRenderPass(
            () -> label, colorView, Optional.empty()
         );
   }
}
