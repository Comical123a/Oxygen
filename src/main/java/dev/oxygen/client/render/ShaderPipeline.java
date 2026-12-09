package dev.oxygen.client.render;

import dev.oxygen.client.ClientAccess;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class ShaderPipeline implements ClientAccess, ShaderPass {
   protected final List<ShaderStage> stages = new ArrayList<>();
   protected final Supplier<RenderTarget> sourceTarget;
   private boolean blendOutput;
   private FilterMode outputFilter = FilterMode.NEAREST;

   @Override
   public CompiledShaderProgram getProgram() {
      if (this.stages.isEmpty()) {
         return null;
      }
      ShaderStage firstStage = this.stages.getFirst();
      return firstStage.getProgram();
   }

   @Override
   public void updateUniforms() {
   }

   protected void enableOutputBlending() {
      this.blendOutput = true;
   }

   protected void enableLinearOutputFiltering() {
      this.outputFilter = FilterMode.LINEAR;
   }

   public ShaderPipeline(RenderTarget sourceTarget) {
      this(() -> sourceTarget);
   }

   /**
    * Pipelines are built while {@code GameRenderer} is still being constructed, when
    * {@code Minecraft#gameRenderer} is not assigned yet. Taking a supplier lets a pipeline read the
    * main render target when it renders, which also tracks {@code RenderTargetUtils} swapping it.
    */
   public ShaderPipeline(Supplier<RenderTarget> sourceTarget) {
      this.sourceTarget = sourceTarget;
   }

   public static RenderTarget mainRenderTarget() {
      return ClientAccess.oxygenMinecraft.gameRenderer.mainRenderTarget();
   }

   public void addStage(ShaderStage stage) {
      this.stages.add(stage);
   }

   @Override
   public void render(Runnable ignoredDraw) {
      if (!this.stages.isEmpty()) {
         RenderTarget currentTarget = this.sourceTarget.get();

         for (ShaderStage stage : this.stages) {
            stage.apply(currentTarget);
            currentTarget = stage.getOutputTarget();
         }

         RenderUtils.blitToMain(
            currentTarget,
            this.blendOutput
               ? ClientRenderPipelines.BLIT_TRANSLUCENT
               : ClientRenderPipelines.BLIT_NO_BLEND,
            this.outputFilter
         );
      }
   }

}
