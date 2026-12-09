package dev.oxygen.client.gui.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ComponentFlagTest {
   @Test
   void eachFlagIsItsOwnBit() {
      assertEquals(1, ComponentFlag.PADDING_SHIFT.getMask());
      assertEquals(2, ComponentFlag.SILENT.getMask());
      assertEquals(4, ComponentFlag.SILENT_HOVER.getMask());
   }

   @Test
   void everyMaskIsASingleBit() {
      for (ComponentFlag flag : ComponentFlag.values()) {
         assertEquals(1, Integer.bitCount(flag.getMask()), flag.name());
      }
   }

   @Test
   void masksNeverOverlap() {
      ComponentFlag[] flags = ComponentFlag.values();
      for (int first = 0; first < flags.length; first++) {
         for (int second = first + 1; second < flags.length; second++) {
            assertEquals(0, flags[first].getMask() & flags[second].getMask(), flags[first] + " vs " + flags[second]);
         }
      }
   }

   @Test
   void flagsCombineIntoAMaskThatCanBeTestedPerFlag() {
      int combined = ComponentFlag.PADDING_SHIFT.getMask() | ComponentFlag.SILENT_HOVER.getMask();
      assertNotEquals(0, combined & ComponentFlag.PADDING_SHIFT.getMask());
      assertNotEquals(0, combined & ComponentFlag.SILENT_HOVER.getMask());
      assertEquals(0, combined & ComponentFlag.SILENT.getMask());
   }

   @Test
   void allMasksTogetherFitInTheLowBits() {
      int all = 0;
      for (ComponentFlag flag : ComponentFlag.values()) {
         all |= flag.getMask();
      }
      assertEquals((1 << ComponentFlag.values().length) - 1, all);
      assertTrue(all > 0);
   }
}
