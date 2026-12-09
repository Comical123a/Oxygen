package dev.oxygen.client.render;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.oxygen.client.ClientAccess;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import dev.oxygen.client.render.OxygenBufferSource.BufferSource;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderType;

public final class NameTagItemRenderer {
   private static final SubmitNodeStorage submitNodes = new SubmitNodeStorage();
   private static final NameTagBufferSource buffers = new NameTagBufferSource();
   private static final FeatureRenderDispatcher featureDispatcher = new FeatureRenderDispatcher(
      ClientAccess.oxygenMinecraft.gameRenderer.renderBuffers(),
      ClientAccess.oxygenMinecraft.getModelManager(),
      ClientAccess.oxygenMinecraft.getAtlasManager(),
      ClientAccess.oxygenMinecraft.font,
      ClientAccess.oxygenMinecraft.gameRenderer.gameRenderState()
   );

   private NameTagItemRenderer() {
   }

   public static SubmitNodeStorage getSubmitNodes() {
      return submitNodes;
   }

   public static void flush() {
      OxygenFeatureRenderer.render(featureDispatcher, submitNodes);
      buffers.endBatch();
   }

   private static final class NameTagBufferSource extends BufferSource {
      private NameTagBufferSource() {
         super();
      }

      @Override
      public VertexConsumer getBuffer(RenderType renderType) {
         return super.getBuffer(ClientRenderTypes.nameTagItem(renderType));
      }
   }
}
