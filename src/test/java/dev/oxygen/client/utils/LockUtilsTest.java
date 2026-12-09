package dev.oxygen.client.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import org.junit.jupiter.api.Test;

class LockUtilsTest {
   @Test
   void runWithLockHoldsTheLockForTheAction() {
      ReentrantLock lock = new ReentrantLock();
      AtomicBoolean heldInside = new AtomicBoolean();
      AtomicBoolean ran = new AtomicBoolean();
      LockUtils.runWithLock(lock, () -> {
         heldInside.set(lock.isHeldByCurrentThread());
         ran.set(true);
      });
      assertTrue(ran.get());
      assertTrue(heldInside.get());
      assertFalse(lock.isLocked());
   }

   @Test
   void runWithLockReleasesTheLockWhenTheActionThrows() {
      ReentrantLock lock = new ReentrantLock();
      assertThrows(IllegalStateException.class, () -> LockUtils.runWithLock(lock, () -> {
         throw new IllegalStateException("boom");
      }));
      assertFalse(lock.isLocked());
   }

   @Test
   void wrappedLockRunsLaterAndStillReleases() {
      ReentrantLock lock = new ReentrantLock();
      AtomicBoolean ran = new AtomicBoolean();
      Runnable wrapped = LockUtils.wrapWithLock(lock, () -> ran.set(true));
      assertFalse(ran.get());
      assertFalse(lock.isLocked());
      wrapped.run();
      assertTrue(ran.get());
      assertFalse(lock.isLocked());
   }

   @Test
   void sharedLockIsReentrant() {
      AtomicBoolean ran = new AtomicBoolean();
      LockUtils.runWithSharedLock(() -> LockUtils.runWithSharedLock(() -> ran.set(true)));
      assertTrue(ran.get());
   }

   @Test
   void wrappedSharedLockCanRunMultipleTimes() {
      AtomicInteger runs = new AtomicInteger();
      Runnable wrapped = LockUtils.wrapWithSharedLock(runs::incrementAndGet);
      wrapped.run();
      wrapped.run();
      assertEquals(2, runs.get());
   }
}
