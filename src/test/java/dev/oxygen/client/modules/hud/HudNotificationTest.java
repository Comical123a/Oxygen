package dev.oxygen.client.modules.hud;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import org.junit.jupiter.api.Test;

class HudNotificationTest {
   @Test
   void storesTheTextAndColor() {
      HudNotification notification = new HudNotification("Hello", 1_000L, Color.GREEN);
      assertEquals("Hello", notification.getText());
      assertSame(Color.GREEN, notification.getColor());
   }

   @Test
   void startsNowAndEndsAfterTheDuration() {
      long before = System.currentTimeMillis();
      HudNotification notification = new HudNotification("Hello", 2_500L, Color.RED);
      long after = System.currentTimeMillis();
      assertTrue(notification.getStartTimeMillis() >= before && notification.getStartTimeMillis() <= after);
      assertEquals(2_500L, notification.getEndTimeMillis() - notification.getStartTimeMillis());
   }

   @Test
   void aZeroDurationEndsWhereItStarts() {
      HudNotification notification = new HudNotification("Hello", 0L, Color.WHITE);
      assertEquals(notification.getStartTimeMillis(), notification.getEndTimeMillis());
   }

   @Test
   void aNegativeDurationEndsBeforeItStarts() {
      HudNotification notification = new HudNotification("Hello", -500L, Color.WHITE);
      assertEquals(-500L, notification.getEndTimeMillis() - notification.getStartTimeMillis());
   }

   @Test
   void veryLongDurationsDoNotOverflowTheEndTime() {
      HudNotification notification = new HudNotification("Hello", Integer.MAX_VALUE * 4L, Color.WHITE);
      assertTrue(notification.getEndTimeMillis() > notification.getStartTimeMillis());
   }

   @Test
   void updateIsANoOpByDefault() {
      HudNotification notification = new HudNotification("Hello", 1_000L, Color.WHITE);
      long start = notification.getStartTimeMillis();
      long end = notification.getEndTimeMillis();
      assertDoesNotThrow(notification::update);
      assertEquals("Hello", notification.getText());
      assertEquals(start, notification.getStartTimeMillis());
      assertEquals(end, notification.getEndTimeMillis());
   }

   @Test
   void musicNotificationsBehaveLikeRegularNotifications() {
      HudNotification notification = new MusicNotification("Now playing", 3_000L, Color.CYAN);
      assertInstanceOf(HudNotification.class, notification);
      assertEquals("Now playing", notification.getText());
      assertSame(Color.CYAN, notification.getColor());
      assertEquals(3_000L, notification.getEndTimeMillis() - notification.getStartTimeMillis());
   }
}
