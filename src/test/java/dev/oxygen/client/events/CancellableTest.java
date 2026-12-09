package dev.oxygen.client.events;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CancellableTest {
   private static final class Flag implements Cancellable {
      private boolean cancelled;

      @Override
      public boolean isCancelled() {
         return this.cancelled;
      }

      @Override
      public void setCancelled(boolean cancelled) {
         this.cancelled = cancelled;
      }
   }

   @Test
   void cancelDelegatesToSetCancelledWithTrue() {
      Flag flag = new Flag();
      flag.cancel();
      assertTrue(flag.isCancelled());
   }

   @Test
   void cancelledStateCanBeClearedThroughTheSetter() {
      Flag flag = new Flag();
      flag.cancel();
      flag.setCancelled(false);
      assertFalse(flag.isCancelled());
   }
}
