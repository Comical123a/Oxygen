package dev.oxygen.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import dev.oxygen.client.render.OxygenBufferSource.BufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;

public final class ChamsBufferSource extends BufferSource {
   public static final ChamsBufferSource INSTANCE = new ChamsBufferSource();
   private final Object2ObjectOpenHashMap<RenderType, VertexConsumer> consumersByRenderType = new Object2ObjectOpenHashMap<>();

   ChamsBufferSource() {
      super();
   }

   @Override
   public VertexConsumer getBuffer(RenderType renderType) {
      // 26.3: RenderType#outputTarget and OutputTarget.ITEM_ENTITY_TARGET no longer exist (every render type
      // draws to the main target), so there is nothing left to special-case here.
      return this.consumersByRenderType.computeIfAbsent(renderType, ignored -> new ChamsVertexConsumer());
   }
}
