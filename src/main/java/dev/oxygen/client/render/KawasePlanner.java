package dev.oxygen.client.render;

/**
 * Turns a legacy gaussian blur radius into a Dual Kawase chain length and tap
 * offset that blur by about the same amount. Pure math, no GPU or Minecraft
 * types, so it can be unit tested on its own.
 */
public final class KawasePlanner {
   public static final int MAX_LEVELS = 6;

   static final float MIN_OFFSET = 0.5F;
   static final float HARD_MAX_OFFSET = 3.0F;
   /** Prefer more (cheaper) levels over a wide tap offset, which starts to show blockiness. */
   static final float SOFT_MAX_OFFSET = 1.5F;
   /**
    * Offsets are rounded to 1/64 so equal plans compare equal (they key the
    * snapshot cache). Coarser steps visibly distort the blur width where the
    * variance curve is steep, near offset 0.5, and made it non-monotonic.
    */
   static final float OFFSET_QUANTUM = 64.0F;
   static final float TABLE_STEP = 0.125F;
   /**
    * Variance of the whole chain per {@code (4^levels - 1) / 3}, sampled for
    * offsets {@code 0.5, 0.625, ... 3.0}. Measured by running the exact
    * down/up kernels (bilinear, clamp-to-edge) on an impulse; the per-level
    * scaling is exact to within a few percent for 2+ levels.
    */
   static final float[] VARIANCE_TABLE = {
      0.9167F, 1.5817F, 2.0336F, 2.4599F, 2.8333F, 3.1822F, 3.5205F, 3.9382F,
      4.3549F, 5.5055F, 6.5000F, 7.4543F, 8.3117F, 9.0929F, 9.8128F, 10.5636F,
      11.2651F, 12.7583F, 14.3019F, 15.9367F, 17.5000F
   };
   /** Below this radius the old gaussian was a no-op; the blur fades in linearly up to it. */
   static final float FULL_STRENGTH_RADIUS = 1.0F;
   static final float MIN_VISIBLE_AMOUNT = 0.02F;
   private static final float MAX_LEGACY_RADIUS = 64.0F;

   /**
    * @param levels number of down/up levels in the chain (1 to {@link #MAX_LEVELS})
    * @param offset tap offset, quantised to 1/64 so equal plans compare equal
    * @param amount how much of the blurred image to mix in (0 to 1); fades the blur in for radii below 1
    */
   public record Plan(int levels, float offset, float amount) {
   }

   private KawasePlanner() {
      throw new AssertionError();
   }

   /**
    * @param width         legacy gaussian radius in framebuffer pixels at full mask coverage
    * @param strength      user multiplier on the gaussian-equivalent blur width
    * @param maxIterations user cap on the chain length
    * @return null when the radius is too small to see
    */
   public static Plan plan(float width, float strength, int maxIterations, int sourceWidth, int sourceHeight) {
      float amount = clamp(width / FULL_STRENGTH_RADIUS, 0.0F, 1.0F);
      if (amount < MIN_VISIBLE_AMOUNT) {
         return null;
      }

      float variance = legacyVariance(width) * strength * strength;
      int cap = Math.max(1, Math.min(maxIterations, MAX_LEVELS));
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
   static float legacyVariance(float width) {
      float radius = Math.min(width, MAX_LEGACY_RADIUS);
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
   static float offsetForVariance(float target) {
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

   /**
    * Forward model of {@link #offsetForVariance}: the variance, in framebuffer
    * pixels squared, that a chain of {@code levels} levels at {@code offset} produces.
    */
   static float chainVariance(int levels, float offset) {
      float position = (clamp(offset, MIN_OFFSET, HARD_MAX_OFFSET) - MIN_OFFSET) / TABLE_STEP;
      int low = Math.min((int)position, VARIANCE_TABLE.length - 2);
      float t = position - low;
      float perLevel = VARIANCE_TABLE[low] + t * (VARIANCE_TABLE[low + 1] - VARIANCE_TABLE[low]);
      return perLevel * ((1 << (2 * levels)) - 1) / 3.0F;
   }

   private static float clamp(float value, float min, float max) {
      return value < min ? min : Math.min(value, max);
   }
}
