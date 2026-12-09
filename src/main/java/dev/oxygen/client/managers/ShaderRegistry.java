package dev.oxygen.client.managers;

import dev.oxygen.client.gui.components.ColorSubmitNodeStorage;
import dev.oxygen.client.render.BaseShaderPass;
import dev.oxygen.client.render.BloomMaskPipeline;
import dev.oxygen.client.render.BloomShaderPass;
import dev.oxygen.client.render.BlurMaskPipeline;
import dev.oxygen.client.render.ColorOutlineBufferSource;
import dev.oxygen.client.render.CustomShaderPass;
import dev.oxygen.client.render.DepthOfFieldPipeline;
import dev.oxygen.client.render.DiscardingBufferSource;
import dev.oxygen.client.render.ESPOutlineShaderPass;
import dev.oxygen.client.render.GradientShaderPass;
import dev.oxygen.client.render.GlowyShaderPipeline;
import dev.oxygen.client.render.NoOpOutlineBufferSource;
import dev.oxygen.client.render.RainbowShaderPass;
import dev.oxygen.client.render.ReloadableShaderPass;
import dev.oxygen.client.render.ShaderPass;
import dev.oxygen.client.render.SkyboxShaderPass;
import dev.oxygen.client.render.SolidShaderPass;
import dev.oxygen.client.render.OxygenFeatureRenderer;

import dev.oxygen.client.ClientAccess;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;

public final class ShaderRegistry implements ClientAccess {
   private static final ColorSubmitNodeStorage submitNodes;
   private static FeatureRenderDispatcher featureDispatcher;
   private static ColorOutlineBufferSource bufferSource;
   private final Object2ObjectOpenHashMap<String, ShaderPass> passes = new Object2ObjectOpenHashMap<>();
   public boolean renderingIntoTarget;
   public boolean renderingHands;

   private static FeatureRenderDispatcher getFeatureDispatcher() {
      if (featureDispatcher == null) {
         featureDispatcher = new FeatureRenderDispatcher(
            ClientAccess.oxygenMinecraft.gameRenderer.renderBuffers(),
            ClientAccess.oxygenMinecraft.getModelManager(),
            ClientAccess.oxygenMinecraft.getAtlasManager(),
            ClientAccess.oxygenMinecraft.font,
            ClientAccess.oxygenMinecraft.gameRenderer.gameRenderState()
         );
      }

      return featureDispatcher;
   }

   public static ColorSubmitNodeStorage getSubmitNodes() {
      return submitNodes;
   }

   public static ColorOutlineBufferSource getBufferSource() {
      if (bufferSource == null) {
         bufferSource = new ColorOutlineBufferSource();
      }

      return bufferSource;
   }

   public ShaderRegistry() {

      this.register("outline", new ESPOutlineShaderPass());

      this.register("solid", new SolidShaderPass());

      this.register("rainbow", new RainbowShaderPass());

      this.register("gradient", new GradientShaderPass());

      this.register("bloom", new BloomShaderPass());

      this.register("custom", new CustomShaderPass());

      this.register("sky", new SkyboxShaderPass());

      this.register("dof", new DepthOfFieldPipeline());

      this.register("blur_mask", new BlurMaskPipeline());

      this.register("bloom_mask", new BloomMaskPipeline());

      this.register("glowy", new GlowyShaderPipeline());
   }

   static {
      submitNodes = new ColorSubmitNodeStorage();
   }

   public ShaderPass getPass(String id) {
      return this.passes.get(id);
   }

   public void reloadAll() {
      for (ShaderPass pass : this.passes.values()) {
         if (pass instanceof ReloadableShaderPass reloadable) {
            reloadable.reload((BaseShaderPass)pass);
         }
      }
   }

   private void register(String id, ShaderPass pass) {
      this.passes.put(id, pass);
   }

   public void render(String id, Runnable draw) {
      ShaderPass pass = this.getPass(id);
      pass.render(draw);
   }

   public static void finishFeatureRendering() {
      OxygenFeatureRenderer.render(getFeatureDispatcher(), getSubmitNodes());
   }

   public static void setRenderColor(int color) {

      getBufferSource()
         .setColorArgb(color);
      getSubmitNodes()
         .setColorArgb(color);
   }

}
