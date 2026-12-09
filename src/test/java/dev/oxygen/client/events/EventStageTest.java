package dev.oxygen.client.events;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EventStageTest {
   @Test
   void preIsPreAndNotPost() {
      assertTrue(EventStage.Pre.isPre());
      assertFalse(EventStage.Pre.isPost());
   }

   @Test
   void postIsPostAndNotPre() {
      assertTrue(EventStage.Post.isPost());
      assertFalse(EventStage.Post.isPre());
   }

   @Test
   void stagesAreDeclaredInPreThenPostOrder() {
      assertArrayEquals(new EventStage[] {EventStage.Pre, EventStage.Post}, EventStage.values());
   }

   @Test
   void stagesAreLookedUpByTheirDeclaredNames() {
      assertEquals(EventStage.Pre, EventStage.valueOf("Pre"));
      assertEquals(EventStage.Post, EventStage.valueOf("Post"));
   }
}
