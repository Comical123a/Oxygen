package dev.oxygen.client.modules.movement;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class ObstacleCorrectionWindowTest {
   /** Longer than the short test window, so entries recorded before it have certainly expired. */
   private static final long EXPIRY_WAIT_MILLIS = 100L;

   @Test
   void aFreshWindowHasNotExceededAnyLimit() {
      assertFalse(new ObstacleCorrectionWindow(3).exceedsLimit());
      assertFalse(new ObstacleCorrectionWindow(0).exceedsLimit());
   }

   @Test
   void theLimitIsOnlyExceededByMoreCorrectionsThanTheMaximum() {
      ObstacleCorrectionWindow window = new ObstacleCorrectionWindow(3);
      for (int index = 0; index < 3; index++) {
         window.recordCorrection();
         assertFalse(window.exceedsLimit(), "after " + (index + 1) + " corrections");
      }
      window.recordCorrection();
      assertTrue(window.exceedsLimit());
   }

   @Test
   void aMaximumOfZeroTripsOnTheFirstCorrection() {
      ObstacleCorrectionWindow window = new ObstacleCorrectionWindow(0);
      window.recordCorrection();
      assertTrue(window.exceedsLimit());
   }

   @Test
   void clearForgetsEveryCorrection() {
      ObstacleCorrectionWindow window = new ObstacleCorrectionWindow(1);
      window.recordCorrection();
      window.recordCorrection();
      assertTrue(window.exceedsLimit());
      window.clear();
      assertFalse(window.exceedsLimit());
   }

   @Test
   void correctionsCanBeRecordedAgainAfterClearing() {
      ObstacleCorrectionWindow window = new ObstacleCorrectionWindow(1);
      window.recordCorrection();
      window.clear();
      window.recordCorrection();
      assertFalse(window.exceedsLimit());
      window.recordCorrection();
      assertTrue(window.exceedsLimit());
   }

   @Test
   void expiredCorrectionsAreDroppedByPruning() throws InterruptedException {
      ObstacleCorrectionWindow window = new ObstacleCorrectionWindow(20, 0);
      window.recordCorrection();
      assertTrue(window.exceedsLimit());
      Thread.sleep(EXPIRY_WAIT_MILLIS);
      window.pruneExpired();
      assertFalse(window.exceedsLimit());
   }

   @Test
   void expiredCorrectionsStillCountUntilPruned() throws InterruptedException {
      ObstacleCorrectionWindow window = new ObstacleCorrectionWindow(20, 0);
      window.recordCorrection();
      Thread.sleep(EXPIRY_WAIT_MILLIS);
      assertTrue(window.exceedsLimit(), "pruning is explicit");
   }

   @Test
   void recentCorrectionsSurvivePruning() {
      ObstacleCorrectionWindow window = new ObstacleCorrectionWindow(60_000, 0);
      window.recordCorrection();
      window.pruneExpired();
      assertTrue(window.exceedsLimit());
   }

   @Test
   void theDefaultWindowIsOneSecond() {
      ObstacleCorrectionWindow window = new ObstacleCorrectionWindow(0);
      window.recordCorrection();
      window.pruneExpired();
      assertTrue(window.exceedsLimit(), "a correction made just now is inside a one second window");
   }

   @Test
   void pruningKeepsOnlyTheCorrectionsInsideTheWindow() throws InterruptedException {
      // Generous margins: the "recent" correction only expires if the thread stalls for over 250 ms.
      ObstacleCorrectionWindow window = new ObstacleCorrectionWindow(250, 1);
      window.recordCorrection();
      window.recordCorrection();
      assertTrue(window.exceedsLimit());
      Thread.sleep(400L);
      window.recordCorrection();
      window.pruneExpired();
      assertFalse(window.exceedsLimit(), "only the newest correction is left, which is within the limit of one");
      window.recordCorrection();
      assertTrue(window.exceedsLimit());
   }

   @Test
   void pruningAnEmptyWindowIsHarmless() {
      ObstacleCorrectionWindow window = new ObstacleCorrectionWindow(3);
      window.pruneExpired();
      assertFalse(window.exceedsLimit());
   }

   @Test
   void correctionsRecordedFromSeveralThreadsAreAllCounted() throws Exception {
      int threads = 4;
      int perThread = 250;
      ObstacleCorrectionWindow atLimit = new ObstacleCorrectionWindow(60_000, threads * perThread);
      ObstacleCorrectionWindow belowLimit = new ObstacleCorrectionWindow(60_000, threads * perThread - 1);
      ExecutorService pool = Executors.newFixedThreadPool(threads);
      try {
         List<Future<?>> futures = new ArrayList<>();
         for (int thread = 0; thread < threads; thread++) {
            futures.add(pool.submit(() -> {
               for (int index = 0; index < perThread; index++) {
                  atLimit.recordCorrection();
                  belowLimit.recordCorrection();
               }
            }));
         }
         for (Future<?> future : futures) {
            future.get(30, TimeUnit.SECONDS);
         }
      } finally {
         pool.shutdownNow();
      }
      assertFalse(atLimit.exceedsLimit(), "exactly the maximum is not over the limit");
      assertTrue(belowLimit.exceedsLimit(), "one more than the maximum is over the limit");
   }
}
