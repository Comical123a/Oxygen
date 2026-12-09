package dev.oxygen.client.render;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;

import dev.oxygen.client.managers.RenderStateManager;
import dev.oxygen.client.managers.RenderTargetRegistry;
import dev.oxygen.client.managers.ShaderRegistry;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;

import com.mojang.renderpearl.backend.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

public class PostProcessShaderPass extends BaseShaderPass {
   private static final Identifier OVERLAY_TEXTURE;
   public static final RenderTarget POST_TARGET;
   protected static int overlayTextureId;

   @Override
   public void updateUniforms() {
      ShaderUniforms projectionUniforms = this.uniforms;
      Matrix4f projectionMatrix = RenderUtils.WORLD_PROJECTION_MATRIX;
      projectionUniforms.set("u_Proj", projectionMatrix);
      ShaderUniforms modelViewUniforms = this.uniforms;
      Matrix4fStack modelViewMatrix = RenderSystem.getModelViewStack();
      modelViewUniforms.set("u_ModelView", modelViewMatrix);
      ShaderUniforms sizeUniforms = this.uniforms;
      float capturedWidth = (ClientAccess.oxygenMinecraft.getWindow()).getWidth();
      float height = (ClientAccess.oxygenMinecraft.getWindow()).getHeight();
      sizeUniforms.set("u_Size", capturedWidth, height);
      this.uniforms.set("u_Texture", 15);
      this.uniforms.set("u_Time", (float)(System.nanoTime() / 1.0E9));
   }

   public PostProcessShaderPass(String vertexResource, String fragmentResource) {
      super(vertexResource, fragmentResource);
   }

   static {
      String overlayPath = "textures/overlay.png";
      String overlayNamespace = "oxygen-mount";
      OVERLAY_TEXTURE = Identifier.fromNamespaceAndPath(overlayNamespace, overlayPath);
      POST_TARGET = RenderTargetRegistry.createRenderTarget("post");
      overlayTextureId = -1;

   }

   @Override
   public void render(Runnable draw) {
      TextureManager capturedTextureManager = ClientAccess.oxygenMinecraft.getTextureManager();
      Identifier overlayResource = OVERLAY_TEXTURE;
      AbstractTexture overlayTexture = capturedTextureManager.getTexture(overlayResource);
      GlTexture overlayGlTexture = (GlTexture)overlayTexture.getTexture();
      overlayTextureId = overlayGlTexture.glId();
      ColorOutlineBufferSource buffers = ShaderRegistry.getBufferSource();
      RenderUtils.clearColor(
         POST_TARGET
      );
      RenderUtils.clearDepth(
         POST_TARGET
      );

      this.renderToTarget(draw);
      if (buffers.hasColor()) {
         buffers.reset();
         this.prepareOutput();
         GlTexture postGlTexture = (GlTexture)POST_TARGET.getColorTexture();
         int postTextureId = postGlTexture.glId();
         ShaderPassRenderState renderState = ShaderPassRenderState.INSTANCE;
         renderState.configure(this, postTextureId);
         RenderStateManager.addStates(
            ShaderPassRenderState.INSTANCE
         );

         PostProcessShaderPass passForQuad = this;
         passForQuad.drawFullscreenQuad();
         RenderStateManager.reset();
      }
   }

   protected void prepareOutput() {
   }

   protected void renderToTarget(Runnable draw) {
      ColorOutlineBufferSource buffers = ShaderRegistry.getBufferSource();
      RenderTargetUtils.overrideRenderTargets(
         POST_TARGET
      );
      ClientContext.shaderRegistry.renderingIntoTarget = true;
      draw.run();
      buffers.endBatchAndClean();
      ClientContext.shaderRegistry.renderingIntoTarget = false;
      RenderTargetUtils.restoreRenderTargets();
   }

   private void drawFullscreenQuad() {
      VertexFormat vertexFormat = DefaultVertexFormat.POSITION;
      PrimitiveTopology quadMode = PrimitiveTopology.QUADS;
      try (ByteBufferBuilder byteBuffer = new ByteBufferBuilder(1024)) {
         BufferBuilder vertices = new BufferBuilder(byteBuffer, quadMode, vertexFormat);

         vertices.addVertex(-1.0F, -1.0F, 0.0F);

         vertices.addVertex(-1.0F, 1.0F, 0.0F);

         vertices.addVertex(1.0F, 1.0F, 0.0F);

         vertices.addVertex(1.0F, -1.0F, 0.0F);
         RenderType renderType = ClientRenderTypes.entityShader();
         MeshData mesh = vertices.buildOrThrow();
         MeshDrawContext.drawMesh(renderType, mesh);
      }
   }

}
