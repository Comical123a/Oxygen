package dev.oxygen.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * 26.3 replacement for the removed {@code OxygenOutlineBufferSource}. Outline geometry is staged like any
 * other render type; the colour is applied by {@link ColorOutlineBufferSource}.
 */
public class OxygenOutlineBufferSource extends OxygenBufferSource {
   private int color;

   public void setColor(int color) {
      this.color = color;
   }

   public int getColor() {
      return this.color;
   }

   public void endOutlineBatch() {
      this.endBatch();
   }

   @Override
   public VertexConsumer getBuffer(RenderType renderType) {
      return super.getBuffer(renderType);
   }
}
