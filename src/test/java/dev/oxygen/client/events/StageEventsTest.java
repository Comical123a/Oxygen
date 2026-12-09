package dev.oxygen.client.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StageEventsTest {
   @Test
   void auraAttackEventExposesItsStageAndTargetId() {
      AuraAttackEvent event = new AuraAttackEvent(EventStage.Post, 4242);
      assertEquals(EventStage.Post, event.getStage());
      assertEquals(4242, event.getEntityId());
   }

   @Test
   void auraAttackEventAllowsNegativeEntityIds() {
      assertEquals(-1, new AuraAttackEvent(EventStage.Pre, -1).getEntityId());
   }

   @Test
   void auraAttackEventCanBeCancelled() {
      AuraAttackEvent event = new AuraAttackEvent(EventStage.Pre, 1);
      assertFalse(event.isCancelled());
      event.cancel();
      assertTrue(event.isCancelled());
   }

   @Test
   void inventoryActionEventExposesItsStage() {
      assertEquals(EventStage.Pre, new InventoryActionEvent(EventStage.Pre).getStage());
      assertEquals(EventStage.Post, new InventoryActionEvent(EventStage.Post).getStage());
   }

   @Test
   void inventoryActionEventCanBeCancelledAndReset() {
      InventoryActionEvent event = new InventoryActionEvent(EventStage.Pre);
      event.cancel();
      assertTrue(event.isCancelled());
      event.resetCancellation();
      assertFalse(event.isCancelled());
   }
}
