package dev.oxygen.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.oxygen.client.ClientAccess;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 26.3 removed {@code BlockRenderDispatcher#renderSingleBlock}. Block geometry is now resolved into a
 * {@link BlockModelRenderState} and submitted through a {@link SubmitNodeCollector}.
 */
public final class OxygenBlockRenderer {
   private static BlockModelResolver resolver;

   private OxygenBlockRenderer() {
   }

   private static BlockModelResolver resolver() {
      if (resolver == null) {
         resolver = new BlockModelResolver(ClientAccess.oxygenMinecraft.getModelManager());
      }

      return resolver;
   }

   public static void submit(
      BlockState state, PoseStack poses, SubmitNodeCollector collector, int light, int overlay, int tint
   ) {
      BlockModelRenderState modelState = new BlockModelRenderState();
      resolver().update(modelState, state, BlockDisplayContext.create());
      modelState.submit(poses, collector, light, overlay, tint);
   }
}
