package com.jagrosh.discordipc.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BackoffTest {
   private static final long MIN = 500L;
   private static final long MAX = 60_000L;

   @Test
   void theFirstDelayIsAtLeastTheMinimumAndAtMostTriple() {
      for (int attempt = 0; attempt < 500; attempt++) {
         long delay = new Backoff(MIN, MAX).nextDelay();
         assertTrue(delay >= MIN, "delay " + delay + " below the minimum");
         assertTrue(delay <= MIN * 3, "delay " + delay + " above 3x the minimum");
      }
   }

   @Test
   void delaysNeverShrinkBetweenAttempts() {
      Backoff backoff = new Backoff(MIN, MAX);
      long previous = 0L;
      for (int attempt = 0; attempt < 200; attempt++) {
         long delay = backoff.nextDelay();
         assertTrue(delay >= previous, "delay shrank from " + previous + " to " + delay);
         previous = delay;
      }
   }

   @Test
   void delaysNeverExceedTheMaximum() {
      Backoff backoff = new Backoff(MIN, MAX);
      for (int attempt = 0; attempt < 500; attempt++) {
         assertTrue(backoff.nextDelay() <= MAX);
      }
   }

   @Test
   void repeatedFailuresEventuallyReachTheMaximum() {
      Backoff backoff = new Backoff(MIN, MAX);
      long delay = 0L;
      for (int attempt = 0; attempt < 500; attempt++) {
         delay = backoff.nextDelay();
      }
      assertEquals(MAX, delay);
   }

   @Test
   void resetStartsTheSequenceOverFromTheMinimum() {
      Backoff backoff = new Backoff(MIN, MAX);
      for (int attempt = 0; attempt < 500; attempt++) {
         backoff.nextDelay();
      }
      backoff.reset();
      long delay = backoff.nextDelay();
      assertTrue(delay <= MIN * 3, "delay " + delay + " should be back in the first-attempt range");
   }

   @Test
   void resettingAFreshBackoffChangesNothing() {
      Backoff backoff = new Backoff(MIN, MAX);
      backoff.reset();
      long delay = backoff.nextDelay();
      assertTrue(delay >= MIN && delay <= MIN * 3);
   }

   @Test
   void aMaximumEqualToTheMinimumPinsTheDelay() {
      Backoff backoff = new Backoff(100L, 100L);
      for (int attempt = 0; attempt < 50; attempt++) {
         assertEquals(100L, backoff.nextDelay());
      }
   }

   @Test
   void aMaximumBelowTheMinimumCapsTheDelayAtTheMaximum() {
      Backoff backoff = new Backoff(1_000L, 400L);
      assertEquals(400L, backoff.nextDelay());
   }
}
