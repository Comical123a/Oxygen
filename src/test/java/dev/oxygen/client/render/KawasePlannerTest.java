package dev.oxygen.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class KawasePlannerTest {
   private static final int WIDTH = 1920;
   private static final int HEIGHT = 1080;

   private static KawasePlanner.Plan plan(float radius) {
      return KawasePlanner.plan(radius, 1.0F, 5, WIDTH, HEIGHT);
   }

   private static double std(float variance) {
      return Math.sqrt(variance);
   }

   @Test
   void radiusTooSmallToSeeProducesNoPlan() {
      assertNull(plan(0.0F));
      assertNull(plan(0.01F));
      assertNull(plan(-3.0F));
      assertNotNull(plan(0.05F));
   }

   @Test
   void blurFadesInLinearlyBelowOnePixelAndIsFullAbove() {
      assertEquals(0.25F, plan(0.25F).amount(), 1e-6F);
      assertEquals(0.5F, plan(0.5F).amount(), 1e-6F);
      assertEquals(1.0F, plan(1.0F).amount(), 1e-6F);
      assertEquals(1.0F, plan(8.0F).amount(), 1e-6F);
   }

   @Test
   void pinnedPlansForCommonRadii() {
      // Reference values come from simulating the exact down/up kernels against
      // the old gaussian; see the FastBlur notes. Changing the table, the soft
      // offset limit or the quantum will move these, deliberately.
      Object[][] expected = {
         {1, 1, 0.5F}, {2, 1, 0.609375F}, {3, 1, 1.0F}, {4, 2, 0.5F}, {6, 2, 0.671875F},
         {8, 2, 1.046875F}, {10, 3, 0.53125F}, {12, 3, 0.609375F}, {16, 3, 0.890625F}
      };
      for (Object[] row : expected) {
         KawasePlanner.Plan plan = plan((int)row[0]);
         assertEquals((int)row[1], plan.levels(), "levels for radius " + row[0]);
         assertEquals((float)row[2], plan.offset(), 1e-6F, "offset for radius " + row[0]);
      }
   }

   @Test
   void offsetsAreQuantisedToSixtyFourthsAndStayInRange() {
      for (float radius = 0.5F; radius <= 16.0F; radius += 0.5F) {
         for (float strength : new float[] {0.5F, 1.0F, 2.0F}) {
            KawasePlanner.Plan plan = KawasePlanner.plan(radius, strength, 6, WIDTH, HEIGHT);
            if (plan == null) {
               continue;
            }
            float scaled = plan.offset() * 64.0F;
            assertEquals(Math.round(scaled), scaled, 1e-4F, "radius " + radius);
            assertTrue(plan.offset() >= KawasePlanner.MIN_OFFSET && plan.offset() <= KawasePlanner.HARD_MAX_OFFSET,
               "offset " + plan.offset() + " out of range for radius " + radius);
            assertTrue(plan.levels() >= 1 && plan.levels() <= KawasePlanner.MAX_LEVELS);
         }
      }
   }

   @Test
   void planBlursByRoughlyTheSameAmountAsTheOldGaussian() {
      for (float radius = 2.0F; radius <= 16.0F; radius += 1.0F) {
         KawasePlanner.Plan plan = plan(radius);
         double wanted = std(KawasePlanner.legacyVariance(radius));
         double got = std(KawasePlanner.chainVariance(plan.levels(), plan.offset()));
         assertEquals(1.0, got / wanted, 0.05, "radius " + radius + ": wanted " + wanted + " got " + got);
      }
   }

   @Test
   void largerRadiusNeverBlursLess() {
      double previous = 0.0;
      for (float radius = 1.0F; radius <= 16.0F; radius += 0.25F) {
         KawasePlanner.Plan plan = plan(radius);
         double variance = KawasePlanner.chainVariance(plan.levels(), plan.offset());
         assertTrue(variance >= previous - 1e-3, "radius " + radius + " blurs less than the previous step");
         previous = variance;
      }
   }

   @Test
   void strengthScalesTheBlur() {
      double weak = variance(KawasePlanner.plan(6.0F, 0.5F, 5, WIDTH, HEIGHT));
      double normal = variance(KawasePlanner.plan(6.0F, 1.0F, 5, WIDTH, HEIGHT));
      double strong = variance(KawasePlanner.plan(6.0F, 2.0F, 5, WIDTH, HEIGHT));
      assertTrue(weak < normal && normal < strong, weak + " < " + normal + " < " + strong);
   }

   private static double variance(KawasePlanner.Plan plan) {
      return KawasePlanner.chainVariance(plan.levels(), plan.offset());
   }

   @Test
   void iterationCapIsRespected() {
      for (int cap = 1; cap <= KawasePlanner.MAX_LEVELS; cap++) {
         for (float radius = 1.0F; radius <= 16.0F; radius += 1.0F) {
            KawasePlanner.Plan plan = KawasePlanner.plan(radius, 2.0F, cap, WIDTH, HEIGHT);
            assertTrue(plan.levels() <= cap, "cap " + cap + " radius " + radius + " -> " + plan.levels());
         }
      }
      KawasePlanner.Plan capped = KawasePlanner.plan(16.0F, 1.0F, 1, WIDTH, HEIGHT);
      assertEquals(1, capped.levels());
      assertEquals(KawasePlanner.HARD_MAX_OFFSET, capped.offset(), 1e-6F, "a too-low cap widens the taps up to the hard limit");
   }

   @Test
   void absurdIterationCapsAreClamped() {
      assertEquals(1, KawasePlanner.plan(16.0F, 1.0F, 0, WIDTH, HEIGHT).levels());
      assertEquals(1, KawasePlanner.plan(16.0F, 1.0F, -4, WIDTH, HEIGHT).levels());
      assertTrue(KawasePlanner.plan(16.0F, 2.0F, 99, WIDTH, HEIGHT).levels() <= KawasePlanner.MAX_LEVELS);
   }

   @Test
   void tinyWindowsNeverGetALevelSmallerThanTwoPixels() {
      for (int size = 1; size <= 128; size++) {
         KawasePlanner.Plan plan = KawasePlanner.plan(16.0F, 2.0F, KawasePlanner.MAX_LEVELS, size, size);
         assertTrue(plan.levels() == 1 || (size >> plan.levels()) >= 2,
            "size " + size + " got " + plan.levels() + " levels");
      }
      assertEquals(1, KawasePlanner.plan(16.0F, 1.0F, 6, 1, 1).levels());
      assertEquals(1, KawasePlanner.plan(16.0F, 1.0F, 6, 4, 4).levels());
   }

   @Test
   void legacyVarianceMatchesTheTruncatedOldKernel() {
      assertEquals(0.5825F, KawasePlanner.legacyVariance(1.0F), 1e-3F);
      assertEquals(8.8859F, KawasePlanner.legacyVariance(6.0F), 1e-2F);
      assertEquals(52.6715F, KawasePlanner.legacyVariance(16.0F), 5e-2F);
   }

   @Test
   void legacyKernelIsNarrowerThanAnUntruncatedGaussian() {
      for (float radius : new float[] {4.0F, 6.0F, 10.0F, 16.0F}) {
         float sigma = 1.0F + radius / 1.5F;
         assertTrue(KawasePlanner.legacyVariance(radius) < sigma * sigma / 2.0F, "radius " + radius);
      }
   }

   @Test
   void legacyVarianceGrowsWithRadiusAndIsCappedAtSixtyFour() {
      float previous = -1.0F;
      for (float radius = 0.0F; radius <= 64.0F; radius += 1.0F) {
         float variance = KawasePlanner.legacyVariance(radius);
         assertTrue(variance >= previous, "radius " + radius);
         previous = variance;
      }
      assertEquals(KawasePlanner.legacyVariance(64.0F), KawasePlanner.legacyVariance(1000.0F), 0.0F);
   }

   @Test
   void varianceTableIsStrictlyIncreasing() {
      for (int i = 1; i < KawasePlanner.VARIANCE_TABLE.length; i++) {
         assertTrue(KawasePlanner.VARIANCE_TABLE[i] > KawasePlanner.VARIANCE_TABLE[i - 1], "entry " + i);
      }
      assertEquals(KawasePlanner.HARD_MAX_OFFSET,
         KawasePlanner.MIN_OFFSET + KawasePlanner.TABLE_STEP * (KawasePlanner.VARIANCE_TABLE.length - 1), 1e-6F,
         "table must span MIN_OFFSET..HARD_MAX_OFFSET");
   }

   @Test
   void offsetLookupClampsAtBothEndsAndHitsTableEntriesExactly() {
      assertEquals(KawasePlanner.MIN_OFFSET, KawasePlanner.offsetForVariance(0.0F), 0.0F);
      assertEquals(KawasePlanner.MIN_OFFSET, KawasePlanner.offsetForVariance(-5.0F), 0.0F);
      assertEquals(KawasePlanner.HARD_MAX_OFFSET, KawasePlanner.offsetForVariance(1000.0F), 0.0F);
      for (int i = 0; i < KawasePlanner.VARIANCE_TABLE.length; i++) {
         float expected = KawasePlanner.MIN_OFFSET + KawasePlanner.TABLE_STEP * i;
         assertEquals(expected, KawasePlanner.offsetForVariance(KawasePlanner.VARIANCE_TABLE[i]), 1e-4F, "entry " + i);
      }
   }

   @Test
   void offsetLookupIsTheInverseOfTheForwardModel() {
      float low = KawasePlanner.VARIANCE_TABLE[0];
      float high = KawasePlanner.VARIANCE_TABLE[KawasePlanner.VARIANCE_TABLE.length - 1];
      for (float target = low + 0.01F; target < high; target += 0.37F) {
         float offset = KawasePlanner.offsetForVariance(target);
         assertEquals(target, KawasePlanner.chainVariance(1, offset), 1e-3F, "target " + target);
      }
   }

   // -- independent check of the calibration table against the shader kernels --------------------

   /** Bilinear lookup with texel centres at i + 0.5 and clamp-to-edge, like the GPU samplers. */
   private static double sample(double[] texture, double u) {
      double x = u * texture.length - 0.5;
      int i = (int)Math.floor(x);
      double t = x - i;
      double a = texture[Math.max(0, Math.min(texture.length - 1, i))];
      double b = texture[Math.max(0, Math.min(texture.length - 1, i + 1))];
      return a + (b - a) * t;
   }

   /**
    * x-marginal of the 2D shader kernels. Bilinear filtering is separable, so the
    * variance along x of the real 2D impulse response equals that of this 1D chain.
    * Down taps (kawase_down.frag): centre 4, the four diagonals fold to -o and +o with weight 2 each, /8.
    * Up taps (kawase_up.frag, h = o / 2 source texels): -2h:1, -h:4, 0:2, +h:4, +2h:1, /12.
    */
   private static double[] runChain(double[] image, int levels, double offset) {
      double[][] stack = new double[levels + 1][];
      stack[0] = image;
      for (int level = 1; level <= levels; level++) {
         double[] source = stack[level - 1];
         double[] result = new double[Math.max(1, source.length / 2)];
         double texel = 1.0 / source.length;
         for (int i = 0; i < result.length; i++) {
            double u = (i + 0.5) / result.length;
            result[i] = (4.0 * sample(source, u) + 2.0 * sample(source, u - offset * texel) + 2.0 * sample(source, u + offset * texel)) / 8.0;
         }
         stack[level] = result;
      }
      double[] current = stack[levels];
      for (int level = levels; level >= 1; level--) {
         double[] target = stack[level - 1];
         double texel = 1.0 / current.length;
         double h = 0.5 * offset * texel;
         double[] result = new double[target.length];
         for (int i = 0; i < result.length; i++) {
            double u = (i + 0.5) / result.length;
            result[i] = (sample(current, u - 2 * h) + 4.0 * sample(current, u - h) + 2.0 * sample(current, u)
               + 4.0 * sample(current, u + h) + sample(current, u + 2 * h)) / 12.0;
         }
         current = result;
      }
      return current;
   }

   private static double simulatedVariance(int levels, double offset) {
      int size = 4096;
      double[] impulse = new double[size];
      impulse[size / 2] = 1.0;
      double[] response = runChain(impulse, levels, offset);
      double total = 0.0;
      double mean = 0.0;
      for (int i = 0; i < response.length; i++) {
         total += response[i];
         mean += response[i] * i;
      }
      mean /= total;
      double variance = 0.0;
      for (int i = 0; i < response.length; i++) {
         variance += response[i] * (i - mean) * (i - mean);
      }
      return variance / total;
   }

   @Test
   void kernelSimulationConservesBrightnessAndTheImpulseResponseSumsToOne() {
      // Sanity check for the simulator itself: weights must sum to 1, so a flat image stays flat.
      for (int levels = 1; levels <= 4; levels++) {
         for (double offset : new double[] {0.5, 1.0, 2.0, 3.0}) {
            double[] flat = new double[1024];
            java.util.Arrays.fill(flat, 0.5);
            for (double value : runChain(flat, levels, offset)) {
               assertEquals(0.5, value, 1e-9, levels + " levels, offset " + offset);
            }
         }
      }
   }

   @Test
   void varianceTableMatchesADirectSimulationOfTheShaderKernels() {
      for (int i = 0; i < KawasePlanner.VARIANCE_TABLE.length; i++) {
         double offset = KawasePlanner.MIN_OFFSET + KawasePlanner.TABLE_STEP * i;
         for (int levels = 2; levels <= 4; levels++) {
            double perLevel = simulatedVariance(levels, offset) * 3.0 / (Math.pow(4.0, levels) - 1.0);
            assertEquals(1.0, perLevel / KawasePlanner.VARIANCE_TABLE[i], 0.08,
               "offset " + offset + ", " + levels + " levels: simulated " + perLevel
                  + " vs table " + KawasePlanner.VARIANCE_TABLE[i]);
         }
      }
   }

   @Test
   void forwardModelTracksTheSimulationForEveryChainLength() {
      for (int levels = 1; levels <= 5; levels++) {
         for (double offset = 0.5; offset <= 3.0; offset += 0.25) {
            double simulated = simulatedVariance(levels, offset);
            double modelled = KawasePlanner.chainVariance(levels, (float)offset);
            // A single level is looser: the table is averaged over 2-4 levels and a lone
            // level has edge effects the others do not.
            double tolerance = levels == 1 ? 0.25 : 0.08;
            assertEquals(1.0, modelled / simulated, tolerance, levels + " levels, offset " + offset);
         }
      }
   }

   @Test
   void chainVarianceScalesWithLevelCount() {
      for (float offset = 0.5F; offset <= 3.0F; offset += 0.25F) {
         float one = KawasePlanner.chainVariance(1, offset);
         assertEquals(one * 5.0F, KawasePlanner.chainVariance(2, offset), one * 1e-4F);
         assertEquals(one * 21.0F, KawasePlanner.chainVariance(3, offset), one * 1e-4F);
      }
   }
}
