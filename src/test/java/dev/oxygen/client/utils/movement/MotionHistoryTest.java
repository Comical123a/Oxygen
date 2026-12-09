package dev.oxygen.client.utils.movement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MotionHistoryTest {
   private static MotionSample sample(double motionX) {
      return new MotionSample(motionX, 0.0, 0.0, 0.0, 0.0, false, false, false);
   }

   @Test
   void startsEmpty() {
      MotionHistory history = new MotionHistory(3);
      assertTrue(history.isEmpty());
      assertNull(history.getLatest());
      assertEquals(0.0, history.average(MotionSample::motionX), 0.0);
      assertEquals(0.0, history.weightedAverage(MotionSample::motionX), 0.0);
   }

   @Test
   void keepsOnlyTheMostRecentSamples() {
      MotionHistory history = new MotionHistory(3);
      for (int i = 1; i <= 5; i++) {
         history.append(sample(i));
      }
      assertEquals(4.0, history.average(MotionSample::motionX), 1e-12, "average of 3, 4, 5");
      assertEquals(5.0, history.getLatest().motionX(), 0.0);
   }

   @Test
   void averageIsThePlainMean() {
      MotionHistory history = new MotionHistory(10);
      history.append(sample(1.0));
      history.append(sample(2.0));
      history.append(sample(6.0));
      assertEquals(3.0, history.average(MotionSample::motionX), 1e-12);
   }

   @Test
   void weightedAverageWeightsNewerSamplesMore() {
      MotionHistory history = new MotionHistory(10);
      history.append(sample(1.0));
      history.append(sample(2.0));
      history.append(sample(3.0));
      // (1*1 + 2*2 + 3*3) / (1 + 2 + 3)
      assertEquals(14.0 / 6.0, history.weightedAverage(MotionSample::motionX), 1e-12);
      assertTrue(history.weightedAverage(MotionSample::motionX) > history.average(MotionSample::motionX));
   }

   @Test
   void weightsRestartAfterEviction() {
      MotionHistory history = new MotionHistory(2);
      history.append(sample(100.0));
      history.append(sample(1.0));
      history.append(sample(3.0));
      // only 1 and 3 remain: (1*1 + 3*2) / 3
      assertEquals(7.0 / 3.0, history.weightedAverage(MotionSample::motionX), 1e-12);
   }

   @Test
   void extractorSelectsTheField() {
      MotionHistory history = new MotionHistory(2);
      history.append(new MotionSample(0.0, 7.0, 0.0, 0.0, 0.0, false, false, false));
      assertEquals(7.0, history.average(MotionSample::motionY), 0.0);
      assertEquals(0.0, history.average(MotionSample::motionX), 0.0);
   }

   @Test
   void clearEmptiesTheHistory() {
      MotionHistory history = new MotionHistory(3);
      history.append(sample(1.0));
      history.clear();
      assertTrue(history.isEmpty());
      assertNull(history.getLatest());
   }

   @Test
   void latestIsTheLastAppendedInstance() {
      MotionHistory history = new MotionHistory(3);
      MotionSample first = sample(1.0);
      MotionSample second = sample(2.0);
      history.append(first);
      history.append(second);
      assertSame(second, history.getLatest());
      assertFalse(history.isEmpty());
   }
}
