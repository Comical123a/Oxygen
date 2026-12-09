package dev.oxygen.client.utils.collections;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class IntPairTest {
   @Test
   void distanceOfAThreeFourFiveTriangle() {
      IntPair a = new IntPair(0, 0);
      IntPair b = new IntPair(3, 4);
      assertEquals(25.0, a.squaredDistanceTo(b), 0.0);
      assertEquals(5.0, a.distanceTo(b), 1e-12);
   }

   @Test
   void distanceIsSymmetricAndZeroToItself() {
      IntPair a = new IntPair(-7, 12);
      IntPair b = new IntPair(5, -3);
      assertEquals(a.squaredDistanceTo(b), b.squaredDistanceTo(a), 0.0);
      assertEquals(0.0, a.distanceTo(a), 0.0);
   }

   @Test
   void worldSizedCoordinatesAreExact() {
      // Minecraft coordinates stay within +-30,000,000, far from where the subtraction overflows.
      IntPair west = new IntPair(-30_000_000, -30_000_000);
      IntPair east = new IntPair(30_000_000, 30_000_000);
      assertEquals(2.0 * Math.pow(60_000_000.0, 2.0), west.squaredDistanceTo(east), 1.0);
      assertEquals(60_000_000.0 * Math.sqrt(2.0), west.distanceTo(east), 1e-3);
   }

   @Test
   void characterization_differencesThatOverflowAnIntWrapBeforeWidening() {
      // The coordinate difference is computed in int arithmetic and only then widened to double,
      // so points more than 2^31 apart on one axis report a wrapped (here: tiny) distance.
      IntPair far = new IntPair(Integer.MAX_VALUE, 0);
      IntPair near = new IntPair(Integer.MIN_VALUE, 0);
      assertEquals(1.0, far.squaredDistanceTo(near), 0.0);
   }

   @Test
   void addIsComponentWise() {
      assertEquals(new IntPair(4, -2), new IntPair(1, 3).add(new IntPair(3, -5)));
      assertEquals(new IntPair(1, 3), new IntPair(1, 3).add(new IntPair(0, 0)));
   }
}
