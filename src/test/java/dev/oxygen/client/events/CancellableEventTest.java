package dev.oxygen.client.events;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CancellableEventTest {
   @Test
   void aNewEventIsNotCancelled() {
      assertFalse(new CancellableEvent().isCancelled());
   }

   @Test
   void cancelMarksTheEventCancelled() {
      CancellableEvent event = new CancellableEvent();
      event.cancel();
      assertTrue(event.isCancelled());
   }

   @Test
   void cancellingTwiceIsHarmless() {
      CancellableEvent event = new CancellableEvent();
      event.cancel();
      event.cancel();
      assertTrue(event.isCancelled());
   }

   @Test
   void resetCancellationUndoesACancel() {
      CancellableEvent event = new CancellableEvent();
      event.cancel();
      event.resetCancellation();
      assertFalse(event.isCancelled());
   }

   @Test
   void resettingAnUncancelledEventKeepsItUncancelled() {
      CancellableEvent event = new CancellableEvent();
      event.resetCancellation();
      assertFalse(event.isCancelled());
   }

   @Test
   void anEventCanBeCancelledAgainAfterAReset() {
      CancellableEvent event = new CancellableEvent();
      event.cancel();
      event.resetCancellation();
      event.cancel();
      assertTrue(event.isCancelled());
   }
}
