package dev.oxygen.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import java.nio.ByteBuffer;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.RenderType;

public final class MeshDrawContext {
   private static final MeshBuffer SHARED_BUFFER = MeshBuffer.create();
   private static RenderType currentRenderType;

   public static RenderType getRenderType() {
      return currentRenderType;
   }

   public static void draw(MeshData mesh) {
      drawMesh(getRenderType(), mesh);
   }

   /**
    * 26.3 removed {@code RenderType#draw(MeshData)}. Upload the built mesh into transient GPU
    * buffers and draw it immediately through the prepared render type.
    *
    * <p>{@link MeshData#close()} only releases the built result, not the owning
    * {@link com.mojang.blaze3d.vertex.ByteBufferBuilder}; callers that allocate one must close it
    * themselves, otherwise its native memory is leaked.
    */
   public static void drawMesh(RenderType renderType, MeshData mesh) {
      if (mesh == null) {
         return;
      }

      if (renderType == null) {
         mesh.close();
         return;
      }

      RenderSystem.assertOnRenderThread();
      MeshData.DrawState state = mesh.drawState();
      ByteBuffer vertexData = mesh.vertexBuffer();
      GpuBuffer vertexBuffer = null;

      try {
         vertexBuffer = RenderSystem.getDevice()
            .createBuffer(() -> "oxygen-mesh-vertices", GpuBuffer.USAGE_VERTEX, vertexData);
         RenderSystem.AutoStorageIndexBuffer sequential = RenderSystem.getSequentialBuffer(state.primitiveTopology());
         sequential.requestIndexCount(state.indexCount());
         GpuBuffer indexBuffer = sequential.getBuffer(state.indexCount());

         StagedVertexBuffer.ExecuteInfo executeInfo = new StagedVertexBuffer.ExecuteInfo(
            vertexBuffer,
            indexBuffer,
            sequential.type(),
            0,
            0,
            state.indexCount(),
            state.primitiveTopology()
         );

         try (RenderPass pass = OxygenFeatureRenderer.createMainPass("Oxygen mesh")) {
            renderType.prepare().drawFromBuffer(executeInfo, pass);
         }
      } finally {
         if (vertexBuffer != null) {
            vertexBuffer.close();
         }
         mesh.close();
      }
   }

   public static void setRenderType(RenderType renderType) {
      currentRenderType = renderType;
   }

   public static void draw(BufferBuilder builder) {
      draw(builder.buildOrThrow());
   }

   public static MeshBuffer getBuffer() {
      return SHARED_BUFFER;
   }
}
