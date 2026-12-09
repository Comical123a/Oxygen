package dev.oxygen.client.utils.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

class RotationRequestTest {
   @Test
   void accessorsReturnTheComponents() {
      float[] angles = {10.0F, -20.0F};
      RotationRequest request = new RotationRequest(angles, 3);
      assertSame(angles, request.angles());
      assertEquals(3, request.priority());
   }

   @Test
   void theSameArrayInstanceMakesRequestsEqual() {
      float[] angles = {1.0F, 2.0F};
      assertEquals(new RotationRequest(angles, 1), new RotationRequest(angles, 1));
   }

   @Test
   void equalArrayContentsInDifferentArraysAreNotEqual() {
      // Records compare array components by reference, so callers must share the array to get equality.
      assertNotEquals(
         new RotationRequest(new float[] {1.0F, 2.0F}, 1),
         new RotationRequest(new float[] {1.0F, 2.0F}, 1)
      );
   }

   @Test
   void aDifferentPriorityMakesRequestsDiffer() {
      float[] angles = {1.0F, 2.0F};
      assertNotEquals(new RotationRequest(angles, 1), new RotationRequest(angles, 2));
   }

   @Test
   void theAnglesAreNotCopied() {
      float[] angles = {1.0F, 2.0F};
      RotationRequest request = new RotationRequest(angles, 0);
      angles[0] = 99.0F;
      assertEquals(99.0F, request.angles()[0], 0.0F);
   }
}
