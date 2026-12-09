package dev.oxygen.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.oxygen.client.ClientAccess;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * 26.3 replacement for the removed {@code OxygenBufferSource}.
 *
 * <p>Geometry is staged through {@link StagedVertexBuffer} and flushed into an immediate render pass
 * on the main render target. This keeps Oxygen's immediate-mode drawing code working while vanilla has
 * moved entity/feature rendering to {@code SubmitNodeCollector}.
 */
public class OxygenBufferSource implements AutoCloseable {
   private static final Set<OxygenBufferSource> LIVE_SOURCES =
      Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
   private final StagedVertexBuffer staging;
   private final Map<RenderType, StagedVertexBuffer.Draw> draws = new LinkedHashMap<>();

   public OxygenBufferSource() {
      this(1536);
   }

   public OxygenBufferSource(int bufferSize) {
      this.staging = new StagedVertexBuffer(() -> "oxygen-immediate", bufferSize);
      LIVE_SOURCES.add(this);
   }

   /**
    * Recycles the GPU buffers of every live staging buffer.
    *
    * <p>Must run once per frame, like vanilla's {@code RenderBuffers.endFrame()}. A staging
    * buffer's {@code endDraw()} only resets the draw list; the acquired GPU buffers stay in the
    * pool's {@code usedThisFrame} list until {@code endFrame()} returns them for reuse.
    */
   public static void endFrameAll() {
      synchronized (LIVE_SOURCES) {
         for (OxygenBufferSource source : LIVE_SOURCES) {
            source.staging.endFrame();
         }
      }
   }

   public static BufferSource immediate() {
      return new BufferSource();
   }

   public static BufferSource immediate(ByteBufferBuilder ignored) {
      ignored.close();
      return new BufferSource();
   }

   public VertexConsumer getBuffer(RenderType renderType) {
      StagedVertexBuffer.Draw draw = this.draws.get(renderType);
      if (draw == null) {
         draw = this.staging.appendDraw(renderType.format(), renderType.primitiveTopology());
         this.draws.put(renderType, draw);
      }
      return this.staging.getVertexBuilder(draw);
   }

   public void endBatch() {
      this.flush();
   }

   public void endBatch(RenderType renderType) {
      this.flush();
   }

   public void endLastBatch() {
      this.flush();
   }

   public boolean isEmpty() {
      return this.draws.isEmpty();
   }

   protected void flush() {
      if (this.draws.isEmpty()) {
         return;
      }

      this.staging.upload();
      Map<RenderType, PreparedRenderType> preparedTypes = new LinkedHashMap<>();
      for (RenderType renderType : this.draws.keySet()) {
         preparedTypes.put(renderType, renderType.prepare());
      }

      RenderTarget target = ClientAccess.oxygenMinecraft.gameRenderer.mainRenderTarget();
      GpuTextureView colorView = target.getColorTextureView();
      GpuTextureView depthView = target.getDepthTextureView();

      try (RenderPass pass = depthView != null
         ? RenderSystem.getDevice().createCommandEncoder().createRenderPass(
            () -> "Oxygen immediate", colorView, Optional.empty(), depthView, OptionalDouble.empty()
         )
         : RenderSystem.getDevice().createCommandEncoder().createRenderPass(
            () -> "Oxygen immediate", colorView, Optional.empty()
         )) {
         for (Map.Entry<RenderType, StagedVertexBuffer.Draw> entry : this.draws.entrySet()) {
            PreparedRenderType prepared = preparedTypes.get(entry.getKey());
            prepared.drawFromBuffer(this.staging.getExecuteInfo(entry.getValue()), pass);
         }
      }

      this.draws.clear();
      this.staging.endDraw();
   }

   @Override
   public void close() {
      LIVE_SOURCES.remove(this);
      this.flush();
      this.staging.close();
   }

   public static class BufferSource extends OxygenBufferSource {
      public BufferSource() {
         super();
      }
   }
}
