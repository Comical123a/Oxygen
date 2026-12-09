package dev.oxygen.client.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ToggleableTest {
   private static final class Switch implements Toggleable {
      private boolean toggled;
      private int enableCalls;
      private int disableCalls;

      @Override
      public void enable() {
         this.toggled = true;
         this.enableCalls++;
      }

      @Override
      public void disable() {
         this.toggled = false;
         this.disableCalls++;
      }

      @Override
      public boolean isToggled() {
         return this.toggled;
      }
   }

   @Test
   void toggleEnablesAnDisabledThing() {
      Switch toggleable = new Switch();
      toggleable.toggle();
      assertTrue(toggleable.isToggled());
      assertEquals(1, toggleable.enableCalls);
      assertEquals(0, toggleable.disableCalls);
   }

   @Test
   void toggleDisablesAnEnabledThing() {
      Switch toggleable = new Switch();
      toggleable.enable();
      toggleable.toggle();
      assertFalse(toggleable.isToggled());
      assertEquals(1, toggleable.disableCalls);
   }

   @Test
   void togglingTwiceReturnsToTheStartingState() {
      Switch toggleable = new Switch();
      toggleable.toggle();
      toggleable.toggle();
      assertFalse(toggleable.isToggled());
   }

   @Test
   void setToggledEnablesWhenCurrentlyDisabled() {
      Switch toggleable = new Switch();
      toggleable.setToggled(true);
      assertTrue(toggleable.isToggled());
      assertEquals(1, toggleable.enableCalls);
   }

   @Test
   void setToggledDisablesWhenCurrentlyEnabled() {
      Switch toggleable = new Switch();
      toggleable.enable();
      toggleable.setToggled(false);
      assertFalse(toggleable.isToggled());
      assertEquals(1, toggleable.disableCalls);
   }

   @Test
   void setToggledToTheCurrentStateDoesNothing() {
      Switch toggleable = new Switch();
      toggleable.setToggled(false);
      assertEquals(0, toggleable.enableCalls);
      assertEquals(0, toggleable.disableCalls);
      toggleable.enable();
      toggleable.setToggled(true);
      assertEquals(1, toggleable.enableCalls, "no second enable");
      assertEquals(0, toggleable.disableCalls);
   }
}
