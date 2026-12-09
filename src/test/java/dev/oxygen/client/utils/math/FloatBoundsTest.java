package dev.oxygen.client.utils.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FloatBoundsTest {
   private static final FloatBounds BOX = new FloatBounds(0.0F, 0.0F, 10.0F, 10.0F);

   @Test
   void sizeFromPositionAndDimensions() {
      FloatBounds bounds = FloatBounds.fromPositionAndSize(2.0F, 3.0F, 4.0F, 5.0F);
      assertEquals(new FloatBounds(2.0F, 3.0F, 6.0F, 8.0F), bounds);
      assertEquals(4.0F, bounds.getWidth(), 0.0F);
      assertEquals(5.0F, bounds.getHeight(), 0.0F);
   }

   @Test
   void expandGrowsEverySide() {
      assertEquals(new FloatBounds(-1.0F, -2.0F, 11.0F, 12.0F), BOX.expand(1.0F, 2.0F));
      assertEquals(new FloatBounds(-3.0F, -3.0F, 13.0F, 13.0F), BOX.expand(3.0F));
      assertEquals(BOX, BOX.expand(0.0F));
   }

   @Test
   void negativeExpandShrinks() {
      assertEquals(new FloatBounds(1.0F, 1.0F, 9.0F, 9.0F), BOX.expand(-1.0F));
   }

   @Test
   void unionCoversAllBounds() {
      FloatBounds union = BOX.union(
         new FloatBounds(-5.0F, 2.0F, 3.0F, 4.0F),
         new FloatBounds(1.0F, 1.0F, 20.0F, 30.0F)
      );
      assertEquals(new FloatBounds(-5.0F, 0.0F, 20.0F, 30.0F), union);
   }

   @Test
   void unionExtendsEachSideIndependently() {
      assertEquals(new FloatBounds(-4.0F, 0.0F, 10.0F, 10.0F), BOX.union(new FloatBounds(-4.0F, 1.0F, 2.0F, 2.0F)), "minX");
      assertEquals(new FloatBounds(0.0F, -4.0F, 10.0F, 10.0F), BOX.union(new FloatBounds(1.0F, -4.0F, 2.0F, 2.0F)), "minY");
      assertEquals(new FloatBounds(0.0F, 0.0F, 14.0F, 10.0F), BOX.union(new FloatBounds(1.0F, 1.0F, 14.0F, 2.0F)), "maxX");
      assertEquals(new FloatBounds(0.0F, 0.0F, 10.0F, 14.0F), BOX.union(new FloatBounds(1.0F, 1.0F, 2.0F, 14.0F)), "maxY");
   }

   @Test
   void unionWithNothingIsTheSameBounds() {
      assertEquals(BOX, BOX.union());
   }

   @Test
   void containsIncludesTheEdges() {
      assertTrue(BOX.contains(0.0, 0.0));
      assertTrue(BOX.contains(10.0, 10.0));
      assertTrue(BOX.contains(5.0, 5.0));
      assertFalse(BOX.contains(-0.001, 5.0));
      assertFalse(BOX.contains(5.0, 10.001));
   }

   @Test
   void overlappingBoundsIntersect() {
      FloatBounds other = new FloatBounds(5.0F, 5.0F, 15.0F, 15.0F);
      assertTrue(BOX.intersects(other));
      assertTrue(other.intersects(BOX), "symmetric");
   }

   @Test
   void containedBoundsIntersect() {
      FloatBounds inner = new FloatBounds(2.0F, 2.0F, 3.0F, 3.0F);
      assertTrue(BOX.intersects(inner));
      assertTrue(inner.intersects(BOX));
   }

   @Test
   void disjointBoundsDoNotIntersect() {
      assertFalse(BOX.intersects(new FloatBounds(20.0F, 0.0F, 30.0F, 10.0F)));
      assertFalse(BOX.intersects(new FloatBounds(0.0F, 20.0F, 10.0F, 30.0F)));
      assertFalse(BOX.intersects(new FloatBounds(-30.0F, -30.0F, -20.0F, -20.0F)));
   }

   @Test
   void boundsThatOnlyTouchDoNotIntersect() {
      assertFalse(BOX.intersects(new FloatBounds(10.0F, 0.0F, 20.0F, 10.0F)));
      assertFalse(BOX.intersects(new FloatBounds(0.0F, 10.0F, 10.0F, 20.0F)));
      assertFalse(new FloatBounds(10.0F, 0.0F, 20.0F, 10.0F).intersects(BOX));
   }
}
