package dev.oxygen.client.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StepHeightEventTest {
   @Test
   void storesTheStageAndInitialHeight() {
      StepHeightEvent event = new StepHeightEvent(EventStage.Post, 0.6F);
      assertEquals(EventStage.Post, event.getStage());
      assertEquals(0.6F, event.getHeight(), 0.0F);
      assertFalse(event.isModified());
   }

   @Test
   void changingTheHeightMarksTheEventModified() {
      StepHeightEvent event = new StepHeightEvent(EventStage.Pre, 0.6F);
      event.setHeight(2.0F);
      assertEquals(2.0F, event.getHeight(), 0.0F);
      assertTrue(event.isModified());
   }

   @Test
   void settingTheSameHeightIsNotAModification() {
      StepHeightEvent event = new StepHeightEvent(EventStage.Pre, 0.6F);
      event.setHeight(0.6F);
      assertFalse(event.isModified());
   }

   @Test
   void modifiedStaysSetEvenIfTheHeightIsRestored() {
      StepHeightEvent event = new StepHeightEvent(EventStage.Pre, 0.6F);
      event.setHeight(2.0F);
      event.setHeight(0.6F);
      assertEquals(0.6F, event.getHeight(), 0.0F);
      assertTrue(event.isModified());
   }

   @Test
   void zeroAndNegativeHeightsAreAccepted() {
      StepHeightEvent event = new StepHeightEvent(EventStage.Pre, 0.6F);
      event.setHeight(0.0F);
      assertEquals(0.0F, event.getHeight(), 0.0F);
      event.setHeight(-1.0F);
      assertEquals(-1.0F, event.getHeight(), 0.0F);
   }
}
