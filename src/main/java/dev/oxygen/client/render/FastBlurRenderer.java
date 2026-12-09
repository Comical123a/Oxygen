package dev.oxygen.client.render;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.managers.RenderTargetRegistry;
import dev.oxygen.client.modules.render.FastBlurModule;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * Dual Kawase blur with cached snapshots.
 *
 * <p>The gaussian this replaces ran two full-resolution passes with an
 * {@code exp()} per tap, every call, every frame. Here the scene is blurred by
 * repeatedly halving it (cheap 5-tap downsamples) and then doubling it back
 * (cheap 8-tap upsamples), so nearly all the work happens at a fraction of the
 * resolution. The last upsample is fused with the mask composite, so the
 * full-resolution cost is a single pass.
 *
 * <p>Blurred scene snapshots are kept in a half-resolution target and reused
 * until they go stale (see {@link FastBlurModule#getRefreshNanos()}), the
 * screen changes, the window is resized or the requested strength changes.
 * Only {@link BlurSource#SCENE} calls may use the cache; anything that has to
 * see content drawn earlier in the frame is blurred live.
 *
 * <p>Everything here runs on the render thread.
 */
public final class FastBlurRenderer {
   private static final int MAX_LEVELS = 6;
   private static final int MASK_UNIT = 16;
   private static final int BLURRED_UNIT = 17;

   private static final float MIN_OFFSET = 0.5F;
   private static final float HARD_MAX_OFFSET = 3.0F;
   /** Prefer more (cheaper) levels over a wide tap offset, which starts to show blockiness. */
   private static final float SOFT_MAX_OFFSET = 1.5F;
   private static final float OFFSET_QUANTUM = 16.0F;
   private static final float TABLE_STEP = 0.125F;
   /**
    * Variance of the whole chain per {@code (4^levels - 1) / 3}, sampled for
    * offsets {@code 0.5, 0.625, ... 3.0}. Measured by running the exact
    * down/up kernels (bilinear, clamp-to-edge) on an impulse; the per-level
    * scaling is exact to within a few percent for 2+ levels.
    */
   private static final float[] VARIANCE_TABLE = {
      0.9167F, 1.5817F, 2.0336F, 2.4599F, 2.8333F, 3.1822F, 3.5205F, 3.9382F,
      4.3549F, 5.5055F, 6.5000F, 7.4543F, 8.3117F, 9.0929F, 9.8128F, 10.5636F,
      11.2651F, 12.7583F, 14.3019F, 15.9367F, 17.5000F
   };
   /** Below this radius the old gaussian was a no-op; the blur fades in linearly up to it. */
   private static final float FULL_STRENGTH_RADIUS = 1.0F;
   private static final float MIN_VISIBLE_AMOUNT = 0.02F;

   private static final RenderTarget[] levels = new RenderTarget[MAX_LEVELS + 1];
   private static final RenderTarget[] chain = new RenderTarget[MAX_LEVELS + 1];
   private static final Map<RenderTarget, PassStage> downStages = new IdentityHashMap<>();
   private static final Map<RenderTarget, PassStage> upStages = new IdentityHashMap<>();
   private static CompiledShaderProgram downProgram;
   private static CompiledShaderProgram upProgram;
   private static CompiledShaderProgram compositeProgram;
   private static CompositeStage compositeStage;
   private static RenderTarget snapshot;
   private static boolean unavailable;

   private static boolean snapshotValid;
   private static int snapshotLevels;
   private static float snapshotOffset;
   private static int snapshotSourceWidth;
   private static int snapshotSourceHeight;
   private static long snapshotTimeNanos;

   private FastBlurRenderer() {
      throw new AssertionError();
   }

   /** Drops the cached snapshot so the next blur takes a fresh one. Cheap; safe to call any time. */
   public static void invalidate() {
      snapshotValid = false;
   }

   /** Drops the snapshot and clears a previous setup failure so the next use retries. */
   public static void reset() {
      snapshotValid = false;
      unavailable = false;
   }

   /**
    * Blurs the main render target through the mask currently held in
    * {@link MaskShaderRenderer#MASK_TARGET}.
    *
    * @param width legacy gaussian radius (in framebuffer pixels) at full mask coverage
    * @return false if FastBlur could not run, in which case nothing was drawn
    *         and the caller should fall back to the gaussian pass
    */
   public static boolean render(FastBlurModule settings, float width, BlurSource source) {
      RenderSystem.assertOnRenderThread();
      if (unavailable) {
         return false;
      }

      RenderTarget main = ClientAccess.oxygenMinecraft.gameRenderer.mainRenderTarget();
      Plan plan = createPlan(width, settings.getStrength(), settings.getMaxIterations(), main.width, main.height);
      if (plan == null) {
         return true;
      }

      try {
         ensureResources();
      } catch (RuntimeException failure) {
         unavailable = true;
         releasePrograms();
         ClientAccess.logger.error("FastBlur could not set up its shaders; using the gaussian blur instead.", failure);
         return false;
      }

      RenderTarget blurred;
      if (source == BlurSource.SCENE && settings.isCacheEnabled()) {
         blurred = ensureSnapshot();
         long now = System.nanoTime();
         if (!isSnapshotFresh(plan, main, now, settings.getRefreshNanos())) {
            blur(main, plan, blurred);
            snapshotValid = true;
            snapshotLevels = plan.levels();
            snapshotOffset = plan.offset();
            snapshotSourceWidth = main.width;
            snapshotSourceHeight = main.height;
            snapshotTimeNanos = now;
         }
      } else {
         blurred = ensureLevel(1);
         blur(main, plan, blurred);
      }

      composite(main, blurred, plan);
      return true;
   }

   private static boolean isSnapshotFresh(Plan plan, RenderTarget main, long now, long refreshNanos) {
      return snapshotValid
         && snapshotLevels == plan.levels()
         && snapshotOffset == plan.offset()
         && snapshotSourceWidth == main.width
         && snapshotSourceHeight == main.height
         && now - snapshotTimeNanos < refreshNanos;
   }

   /**
    * Runs the down/up chain. {@code main} is level 0; the result ends up in
    * {@code halfResult} (level 1), so no copy is needed afterwards. Levels 2+
    * are scratch and shared by every call.
    */
   private static void blur(RenderTarget main, Plan plan, RenderTarget halfResult) {
      int count = plan.levels();
      chain[0] = main;
      chain[1] = halfResult;
      for (int level = 2; level <= count; level++) {
         chain[level] = ensureLevel(level);
      }

      for (int level = 1; level <= count; level++) {
         RenderTarget input = chain[level - 1];
         PassStage stage = stageFor(downStages, downProgram, chain[level]);
         stage.configure(input, plan.offset());
         stage.apply(input);
      }

      for (int level = count; level >= 2; level--) {
         RenderTarget input = chain[level];
         PassStage stage = stageFor(upStages, upProgram, chain[level - 1]);
         stage.configure(input, plan.offset());
         stage.apply(input);
      }
      chain[0] = null;
   }

   private static void composite(RenderTarget main, RenderTarget blurred, Plan plan) {
      compositeStage.configure(blurred, plan.offset(), plan.amount());
      compositeStage.apply(main);
      RenderUtils.blitToMain(
         MaskShaderRenderer.HORIZONTAL_TARGET,
         ClientRenderPipelines.BLIT_NO_BLEND,
         FilterMode.NEAREST
      );
   }

   private static PassStage stageFor(Map<RenderTarget, PassStage> stages, CompiledShaderProgram program, RenderTarget output) {
      PassStage stage = stages.get(output);
      if (stage == null) {
         stage = new PassStage(program, output);
         stages.put(output, stage);
      }
      return stage;
   }

   private static void ensureResources() {
      if (compositeStage != null) {
         return;
      }
      downProgram = CompiledShaderProgram.fromResources("base.vert", "fastblur/kawase_down.frag");
      upProgram = CompiledShaderProgram.fromResources("base.vert", "fastblur/kawase_up.frag");
      compositeProgram = CompiledShaderProgram.fromResources("base.vert", "fastblur/kawase_composite.frag");
      compositeStage = new CompositeStage(compositeProgram, MaskShaderRenderer.HORIZONTAL_TARGET);
   }

   private static void releasePrograms() {
      if (downProgram != null) {
         downProgram.delete();
         downProgram = null;
      }
      if (upProgram != null) {
         upProgram.delete();
         upProgram = null;
      }
      if (compositeProgram != null) {
         compositeProgram.delete();
         compositeProgram = null;
      }
      compositeStage = null;
      downStages.clear();
      upStages.clear();
   }

   /** Level {@code n} is {@code 1/2^n} of the window size and is resized with the other registered targets. */
   private static RenderTarget ensureLevel(int level) {
      RenderTarget target = levels[level];
      if (target == null) {
         target = RenderTargetRegistry.createRenderTarget("oxygen_fastblur_" + level, 1 << level);
         levels[level] = target;
      }
      return target;
   }

   private static RenderTarget ensureSnapshot() {
      if (snapshot == null) {
         snapshot = RenderTargetRegistry.createRenderTarget("oxygen_fastblur_snapshot", 2);
      }
      return snapshot;
   }

   /**
    * Turns a legacy gaussian radius into a chain length and tap offset that
    * blur by about the same amount.
    *
    * @return null when the radius is too small to see
    */
   private static Plan createPlan(float width, float strength, int maxIterations, int sourceWidth, int sourceHeight) {
      float amount = Mth.clamp(width / FULL_STRENGTH_RADIUS, 0.0F, 1.0F);
      if (amount < MIN_VISIBLE_AMOUNT) {
         return null;
      }

      float variance = legacyVariance(width) * strength * strength;
      int cap = Mth.clamp(maxIterations, 1, MAX_LEVELS);
      int smallestSide = Math.min(sourceWidth, sourceHeight);
      while (cap > 1 && (smallestSide >> cap) < 2) {
         cap--;
      }

      for (int count = 1; count <= cap; count++) {
         float perLevel = 3.0F * variance / ((1 << (2 * count)) - 1);
         float offset = offsetForVariance(perLevel);
         if (offset <= SOFT_MAX_OFFSET || count == cap) {
            return new Plan(count, Math.round(offset * OFFSET_QUANTUM) / OFFSET_QUANTUM, amount);
         }
      }
      return null;
   }

   /**
    * Variance of the kernel the old shader actually used, truncation at
    * {@code +-width} included. That kernel is noticeably narrower than a full
    * gaussian with the same sigma, so matching it keeps the blur the same size.
    */
   private static float legacyVariance(float width) {
      float radius = Math.min(width, 64.0F);
      float sigma = 1.0F + radius / 1.5F;
      float sumWeight = 0.0F;
      float sumX = 0.0F;
      float sumXX = 0.0F;
      for (float x = -radius; x <= radius; x += 1.0F) {
         float weight = (float)Math.exp(-(x * x) / (sigma * sigma));
         sumWeight += weight;
         sumX += weight * x;
         sumXX += weight * x * x;
      }
      float mean = sumX / sumWeight;
      return Math.max(sumXX / sumWeight - mean * mean, 0.0F);
   }

   /** Inverse of {@link #VARIANCE_TABLE}: the tap offset whose per-level variance is {@code target}. */
   private static float offsetForVariance(float target) {
      int last = VARIANCE_TABLE.length - 1;
      if (target <= VARIANCE_TABLE[0]) {
         return MIN_OFFSET;
      }
      if (target >= VARIANCE_TABLE[last]) {
         return HARD_MAX_OFFSET;
      }
      for (int i = 0; i < last; i++) {
         if (target <= VARIANCE_TABLE[i + 1]) {
            float t = (target - VARIANCE_TABLE[i]) / (VARIANCE_TABLE[i + 1] - VARIANCE_TABLE[i]);
            return MIN_OFFSET + TABLE_STEP * (i + t);
         }
      }
      return HARD_MAX_OFFSET;
   }

   private static void clampBoundTextureToEdge() {
      GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
      GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
   }

   private record Plan(int levels, float offset, float amount) {
   }

   /** One downsample or upsample pass. The input is always the previous level, bound as {@code u_Texture}. */
   private static final class PassStage extends RenderTargetShaderStage {
      private float inputWidth = 1.0F;
      private float inputHeight = 1.0F;
      private float offset = 1.0F;

      private PassStage(CompiledShaderProgram program, RenderTarget outputTarget) {
         super(program, outputTarget);
      }

      private void configure(RenderTarget input, float offset) {
         this.inputWidth = input.width;
         this.inputHeight = input.height;
         this.offset = offset;
      }

      @Override
      public void updateUniforms() {
         super.updateUniforms();
         this.uniforms.set("u_InputTexel", 1.0F / this.inputWidth, 1.0F / this.inputHeight);
         this.uniforms.set("u_Offset", this.offset);
      }
   }

   /** Final upsample fused with the mask composite; reads the live scene, writes a scratch target. */
   private static final class CompositeStage extends RenderTargetShaderStage {
      private RenderTarget blurred;
      private float offset = 1.0F;
      private float amount = 1.0F;

      private CompositeStage(CompiledShaderProgram program, RenderTarget outputTarget) {
         super(program, outputTarget);
      }

      private void configure(RenderTarget blurred, float offset, float amount) {
         this.blurred = blurred;
         this.offset = offset;
         this.amount = amount;
      }

      @Override
      public void updateUniforms() {
         super.updateUniforms();
         this.uniforms.set("u_Mask", MASK_UNIT, MaskShaderRenderer.MASK_TARGET);
         clampBoundTextureToEdge();
         this.uniforms.set("u_Blurred", BLURRED_UNIT, this.blurred);
         clampBoundTextureToEdge();
         this.uniforms.set("u_BlurTexel", 1.0F / this.blurred.width, 1.0F / this.blurred.height);
         this.uniforms.set("u_Offset", this.offset);
         this.uniforms.set("u_Amount", this.amount);
      }
   }
}
