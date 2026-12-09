package dev.oxygen.client.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LivingEntityRotationEventTest {
   @Test
   void storesYawPitchAndTheJumpFlag() {
      LivingEntityRotationEvent event = new LivingEntityRotationEvent(10.0F, -20.0F, true);
      assertEquals(10.0F, event.getYaw(), 0.0F);
      assertEquals(-20.0F, event.getPitch(), 0.0F);
      assertTrue(event.isJump());
   }

   @Test
   void jumpFlagCanBeFalse() {
      assertFalse(new LivingEntityRotationEvent(0.0F, 0.0F, false).isJump());
   }

   @Test
   void yawAndPitchCanBeOverwrittenIndependently() {
      LivingEntityRotationEvent event = new LivingEntityRotationEvent(10.0F, -20.0F, false);
      event.setYaw(100.0F);
      assertEquals(100.0F, event.getYaw(), 0.0F);
      assertEquals(-20.0F, event.getPitch(), 0.0F);
      event.setPitch(45.0F);
      assertEquals(100.0F, event.getYaw(), 0.0F);
      assertEquals(45.0F, event.getPitch(), 0.0F);
   }

   @Test
   void changingTheRotationDoesNotCancelTheEvent() {
      LivingEntityRotationEvent event = new LivingEntityRotationEvent(0.0F, 0.0F, false);
      event.setYaw(5.0F);
      event.setPitch(5.0F);
      assertFalse(event.isCancelled());
   }

   @Test
   void theEventCanBeCancelled() {
      LivingEntityRotationEvent event = new LivingEntityRotationEvent(0.0F, 0.0F, false);
      event.cancel();
      assertTrue(event.isCancelled());
   }

   @Test
   void aiStepEventExposesItsYawAndPitch() {
      LivingEntityRotationEvent.LivingEntityAiStepEvent event =
         new LivingEntityRotationEvent.LivingEntityAiStepEvent(33.0F, -7.0F);
      assertEquals(33.0F, event.getYaw(), 0.0F);
      assertEquals(-7.0F, event.getPitch(), 0.0F);
   }

   @Test
   void aiStepEventCanBeCancelled() {
      LivingEntityRotationEvent.LivingEntityAiStepEvent event =
         new LivingEntityRotationEvent.LivingEntityAiStepEvent(0.0F, 0.0F);
      assertFalse(event.isCancelled());
      event.cancel();
      assertTrue(event.isCancelled());
   }
}
