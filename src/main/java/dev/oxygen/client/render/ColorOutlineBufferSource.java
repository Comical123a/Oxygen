package dev.oxygen.client.render;

import dev.oxygen.client.utils.inventory.NoOpVertexConsumer;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Optional;
import java.util.function.Supplier;
import dev.oxygen.client.render.OxygenBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;

public class ColorOutlineBufferSource extends OxygenBufferSource {
   private final BufferSource buffers = OxygenBufferSource.immediate(
      new ByteBufferBuilder(1536)
   );
   private int colorArgb;
   private boolean colorSet;

   public int getColorArgb() {
      return this.colorArgb;
   }

   public void endBatchAndClean() {
      this.buffers.endBatch();
      BufferSourceUtils.cleanup(
         this.buffers
      );
   }

   public void reset() {
      this.colorSet = false;
   }

   public boolean hasColor() {
      return this.colorSet;
   }

   @Override
   public VertexConsumer getBuffer(RenderType renderType) {
      if (renderType.isOutline()) {
         return new ColorOutlineBufferSource.OutlineVertexConsumer(
            this, this.buffers.getBuffer(renderType)
         );
      }

      Optional<RenderType> outlineType = renderType.outline();
      return outlineType.isPresent()
         ? new ColorOutlineBufferSource.OutlineVertexConsumer(
            this,
            this.buffers.getBuffer(outlineType.get())
         )
         : NoOpVertexConsumer.INSTANCE;
   }

   public void setColorArgb(int argb) {
      this.colorArgb = argb;
      this.colorSet = true;
   }

   public static class SuppliedBufferSource extends BufferSource {
      private final Supplier<? extends OxygenBufferSource> sourceSupplier;

      public SuppliedBufferSource(Supplier<? extends OxygenBufferSource> sourceSupplier) {
         super();
         this.sourceSupplier = sourceSupplier;
      }

      @Override
      public VertexConsumer getBuffer(RenderType renderType) {
         return this.sourceSupplier.get()
            .getBuffer(renderType);
      }

      @Override
      public void endBatch() {
      }

      @Override
      public void endBatch(RenderType renderType) {
      }

   }

   private record OutlineVertexConsumer(
      ColorOutlineBufferSource source,
      VertexConsumer delegate
   ) implements VertexConsumer {

      @Override
      public VertexConsumer addVertex(float x, float y, float z) {
         this.delegate
            .addVertex(x, y, z)
            .setColor(
               this.source
                  .getColorArgb()
            );
         return this;
      }

      @Override
      public VertexConsumer setColor(int red, int green, int blue, int alpha) {
         return this;
      }

      @Override
      public VertexConsumer setColor(int argb) {
         return this;
      }

      @Override
      public VertexConsumer setUv(float u, float v) {
         this.delegate.setUv(u, v);
         return this;
      }

      @Override
      public VertexConsumer setUv3(float u, float v) {
         this.delegate.setUv3(u, v);
         return this;
      }

      @Override
      public VertexConsumer setUv1(int u, int v) {
         return this;
      }

      @Override
      public VertexConsumer setUv2(int u, int v) {
         return this;
      }

      @Override
      public VertexConsumer setNormal(float x, float y, float z) {
         return this;
      }

      @Override
      public VertexConsumer setLineWidth(float width) {
         return this;
      }
   }
}
