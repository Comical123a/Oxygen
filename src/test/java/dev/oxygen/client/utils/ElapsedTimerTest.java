package dev.oxygen.client.utils;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class ElapsedTimerTest {
   private static final long TEN_MINUTES = 600_000L;

   @Test
   void aNewTimerCountsAsLongElapsed() {
      ElapsedTimer timer = new ElapsedTimer();
      assertTrue(timer.hasElapsed(TEN_MINUTES));
      assertTrue(timer.hasElapsed(5, TimeUnit.HOURS));
      assertFalse(timer.hasElapsed(Long.MAX_VALUE));
   }

   @Test
   void resetStartsACountdown() {
      ElapsedTimer timer = new ElapsedTimer();
      timer.reset();
      assertFalse(timer.hasElapsed(TEN_MINUTES));
      assertTrue(timer.hasElapsed(0L));
   }

   @Test
   void clearGoesBackToTheNeverStartedState() {
      ElapsedTimer timer = new ElapsedTimer();
      timer.reset();
      timer.clear();
      assertTrue(timer.hasElapsed(TEN_MINUTES));
   }

   @Test
   void hasElapsedUsesAnInclusiveThreshold() {
      ElapsedTimer timer = new ElapsedTimer();
      timer.setTime(System.currentTimeMillis() - 5_000L);
      assertTrue(timer.hasElapsed(4_000L));
      assertFalse(timer.hasElapsed(60_000L));
   }

   @Test
   void hasElapsedAndResetOnlyResetsWhenItFires() {
      ElapsedTimer timer = new ElapsedTimer();
      timer.setTime(System.currentTimeMillis() - 5_000L);
      assertFalse(timer.hasElapsedAndReset(60_000L), "not elapsed yet");
      assertTrue(timer.hasElapsed(4_000L), "and the start time was left alone");
      assertTrue(timer.hasElapsedAndReset(4_000L));
      assertFalse(timer.hasElapsed(4_000L), "reset when it fired");
   }

   @Test
   void unitOverloadsConvertToMilliseconds() {
      ElapsedTimer timer = new ElapsedTimer();
      timer.setTime(System.currentTimeMillis() - 2_500L);
      assertTrue(timer.hasElapsed(2, TimeUnit.SECONDS));
      assertTrue(timer.hasElapsed(1_500, TimeUnit.MILLISECONDS));
      assertFalse(timer.hasElapsed(10, TimeUnit.SECONDS));
      assertFalse(timer.hasElapsed(1, TimeUnit.MINUTES));
      assertFalse(timer.hasElapsed(1, TimeUnit.HOURS));
      assertFalse(timer.hasElapsed(1, TimeUnit.DAYS));
      assertTrue(timer.hasElapsed(1_000_000.0, TimeUnit.NANOSECONDS));
      assertTrue(timer.hasElapsed(1_000.0, TimeUnit.MICROSECONDS));
   }

   @Test
   void setTimeWithAUnitStoresTheConvertedTimestamp() {
      // The (value, unit) overload stores the converted value as an absolute timestamp.
      Object[][] cases = {
         {1.5, TimeUnit.SECONDS, 1_500L},
         {2.0, TimeUnit.MINUTES, 120_000L},
         {1.0, TimeUnit.HOURS, 3_600_000L},
         {1.0, TimeUnit.DAYS, 86_400_000L},
         {3.5e6, TimeUnit.NANOSECONDS, 3L},
         {2500.0, TimeUnit.MICROSECONDS, 2L},
         {42.0, TimeUnit.MILLISECONDS, 42L},
      };
      for (Object[] row : cases) {
         ElapsedTimer timer = new ElapsedTimer();
         long before = System.currentTimeMillis();
         timer.setTime((double)row[0], (TimeUnit)row[1]);
         long elapsed = timer.elapsedMillis();
         long after = System.currentTimeMillis();
         long storedTimestamp = (long)row[2];
         assertTrue(elapsed + storedTimestamp >= before && elapsed + storedTimestamp <= after,
            row[1] + ": expected stored timestamp " + storedTimestamp);
      }
   }
}
