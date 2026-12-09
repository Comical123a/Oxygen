package dev.oxygen.client.modules.player;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SlotCapacityTest {
   @Test
   void gettersReturnTheConstructorArguments() {
      SlotCapacity slot = new SlotCapacity(7, 64, 12);
      assertEquals(7, slot.getSlotIndex());
      assertEquals(64, slot.getCapacity());
      assertEquals(12, slot.getCount());
   }

   @Test
   void setCountStoresValuesWithinTheCapacity() {
      SlotCapacity slot = new SlotCapacity(0, 64, 0);
      slot.setCount(40);
      assertEquals(40, slot.getCount());
   }

   @Test
   void setCountAcceptsExactlyTheCapacity() {
      SlotCapacity slot = new SlotCapacity(0, 64, 0);
      slot.setCount(64);
      assertEquals(64, slot.getCount());
   }

   @Test
   void setCountClampsToTheCapacity() {
      SlotCapacity slot = new SlotCapacity(0, 16, 0);
      slot.setCount(100);
      assertEquals(16, slot.getCount());
      slot.setCount(Integer.MAX_VALUE);
      assertEquals(16, slot.getCount());
   }

   @Test
   void theCapacityNeverChanges() {
      SlotCapacity slot = new SlotCapacity(0, 16, 0);
      slot.setCount(100);
      assertEquals(16, slot.getCapacity());
   }

   @Test
   void theCountCanBeLoweredAgain() {
      SlotCapacity slot = new SlotCapacity(0, 64, 64);
      slot.setCount(3);
      assertEquals(3, slot.getCount());
   }

   @Test
   void unstackableItemsHaveACapacityOfOne() {
      SlotCapacity slot = new SlotCapacity(3, 1, 0);
      slot.setCount(2);
      assertEquals(1, slot.getCount());
   }
}
