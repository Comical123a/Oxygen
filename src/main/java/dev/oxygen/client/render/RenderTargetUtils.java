package dev.oxygen.client.render;

import dev.oxygen.client.ClientAccess;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.oxygen.mixin.GameRendererAccessor;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import org.apache.commons.io.IOUtils;

public final class RenderTargetUtils implements ClientAccess {
   private static final Deque<TargetState> savedTargets = new ArrayDeque<>();

   public static void popFramebuffer() {
      ((LevelRendererFramebufferAccess)ClientAccess.oxygenMinecraft.levelRenderer).oxygen$popFramebuffer();
   }

   public static void restoreRenderTargets() {
      TargetState previous = savedTargets.pop();
      popFramebuffer();
      setMainRenderTarget(previous.mainTarget());
   }

   private RenderTargetUtils() {
      throw new AssertionError();
   }

   public static void pushFramebuffer(RenderTarget target) {
      ((LevelRendererFramebufferAccess)ClientAccess.oxygenMinecraft.levelRenderer)
         .oxygen$pushFramebuffer(target);
   }

   public static void overrideRenderTargets(RenderTarget target) {
      TargetState previous = new TargetState(
         ClientAccess.oxygenMinecraft.gameRenderer.mainRenderTarget()
      );
      pushFramebuffer(target);
      savedTargets.push(previous);
      setMainRenderTarget(target);
   }

   private record TargetState(RenderTarget mainTarget) {}

   public static void setMainRenderTarget(RenderTarget target) {
      ((GameRendererAccessor)ClientAccess.oxygenMinecraft.gameRenderer)
         .oxygen$setMainRenderTarget(target);
   }

   public static String readShaderSource(String resourcePath) {
      try {
         InputStream stream = BaseShaderPass.class.getResourceAsStream("/assets/oxygen/shaders/" + resourcePath);
         assert stream != null;
         return IOUtils.toString(stream, StandardCharsets.UTF_8);
      } catch (IOException | AssertionError failure) {
         failure.printStackTrace();
         return "";
      }
   }
}
