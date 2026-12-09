package dev.oxygen.client.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FireworkRocketEntityTickEventTest {
   @Test
   void startsWithTheGivenRotationAndNotCancelled() {
      FireworkRocketEntityTickEvent event = new FireworkRocketEntityTickEvent(12.0F, -34.0F);
      assertEquals(12.0F, event.getYaw(), 0.0F);
      assertEquals(-34.0F, event.getPitch(), 0.0F);
      assertFalse(event.isCancelled());
   }

   @Test
   void settingTheYawStoresItAndCancelsTheEvent() {
      FireworkRocketEntityTickEvent event = new FireworkRocketEntityTickEvent(12.0F, -34.0F);
      event.setYaw(90.0F);
      assertEquals(90.0F, event.getYaw(), 0.0F);
      assertEquals(-34.0F, event.getPitch(), 0.0F);
      assertTrue(event.isCancelled());
   }

   @Test
   void settingThePitchStoresItAndCancelsTheEvent() {
      FireworkRocketEntityTickEvent event = new FireworkRocketEntityTickEvent(12.0F, -34.0F);
      event.setPitch(45.0F);
      assertEquals(12.0F, event.getYaw(), 0.0F);
      assertEquals(45.0F, event.getPitch(), 0.0F);
      assertTrue(event.isCancelled());
   }

   @Test
   void theCancellationCanBeResetAfterwards() {
      FireworkRocketEntityTickEvent event = new FireworkRocketEntityTickEvent(0.0F, 0.0F);
      event.setYaw(1.0F);
      event.resetCancellation();
      assertFalse(event.isCancelled());
   }
}
