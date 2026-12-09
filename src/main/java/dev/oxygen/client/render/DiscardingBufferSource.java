package dev.oxygen.client.render;

import dev.oxygen.client.utils.inventory.NoOpVertexConsumer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.oxygen.client.render.OxygenBufferSource.BufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;

public class DiscardingBufferSource extends BufferSource {
   public static final DiscardingBufferSource INSTANCE = new DiscardingBufferSource();

   @Override
   public void endBatch(RenderType renderType) {
   }

   private DiscardingBufferSource() {
      super();
   }

   @Override
   public void endBatch() {
   }

   @Override
   public VertexConsumer getBuffer(RenderType renderType) {
      return NoOpVertexConsumer.INSTANCE;
   }
}
