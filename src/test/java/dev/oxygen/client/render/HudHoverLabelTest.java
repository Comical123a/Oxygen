package dev.oxygen.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HudHoverLabelTest {
   @Test
   void aNewLabelIsHiddenAndEmpty() {
      HudHoverLabel label = new HudHoverLabel();
      assertFalse(label.isVisible());
      assertNull(label.getText());
      assertEquals(0.0F, label.getX(), 0.0F);
      assertEquals(0.0F, label.getY(), 0.0F);
      assertEquals(0, label.getHorizontalDirection());
   }

   @Test
   void showSetsEverythingAndMakesTheLabelVisible() {
      HudHoverLabel label = new HudHoverLabel();
      label.show("Tooltip", 12.5F, 40.0F, -1);
      assertTrue(label.isVisible());
      assertEquals("Tooltip", label.getText());
      assertEquals(12.5F, label.getX(), 0.0F);
      assertEquals(40.0F, label.getY(), 0.0F);
      assertEquals(-1, label.getHorizontalDirection());
   }

   @Test
   void showingAgainReplacesThePreviousValues() {
      HudHoverLabel label = new HudHoverLabel();
      label.show("first", 1.0F, 2.0F, 1);
      label.show("second", 3.0F, 4.0F, -1);
      assertEquals("second", label.getText());
      assertEquals(3.0F, label.getX(), 0.0F);
      assertEquals(4.0F, label.getY(), 0.0F);
      assertEquals(-1, label.getHorizontalDirection());
   }

   @Test
   void visibilityCanBeTurnedOffWithoutLosingTheText() {
      HudHoverLabel label = new HudHoverLabel();
      label.show("Tooltip", 1.0F, 2.0F, 1);
      label.setVisible(false);
      assertFalse(label.isVisible());
      assertEquals("Tooltip", label.getText());
   }

   @Test
   void showMakesAHiddenLabelVisibleAgain() {
      HudHoverLabel label = new HudHoverLabel();
      label.show("a", 0.0F, 0.0F, 0);
      label.setVisible(false);
      label.show("b", 0.0F, 0.0F, 0);
      assertTrue(label.isVisible());
   }

   @Test
   void settersChangeOnlyTheirOwnField() {
      HudHoverLabel label = new HudHoverLabel();
      label.show("text", 1.0F, 2.0F, 1);
      label.setX(10.0F);
      assertEquals(10.0F, label.getX(), 0.0F);
      assertEquals(2.0F, label.getY(), 0.0F);
      label.setY(20.0F);
      assertEquals(10.0F, label.getX(), 0.0F);
      assertEquals(20.0F, label.getY(), 0.0F);
      label.setText("changed");
      assertEquals("changed", label.getText());
      label.setHorizontalDirection(-1);
      assertEquals(-1, label.getHorizontalDirection());
      assertTrue(label.isVisible());
   }
}
