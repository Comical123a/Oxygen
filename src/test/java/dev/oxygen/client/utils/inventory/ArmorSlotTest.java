package dev.oxygen.client.utils.inventory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ArmorSlotTest {
   @Test
   void slotsRunFromHelmetDownToBoots() {
      assertArrayEquals(
         new ArmorSlot[] {ArmorSlot.HELMET, ArmorSlot.CHESTPLATE, ArmorSlot.LEGGINGS, ArmorSlot.BOOTS},
         ArmorSlot.values()
      );
   }

   @Test
   void inventoryIndicesAreTheFourSlotsAfterTheMainInventory() {
      assertEquals(39, ArmorSlot.HELMET.getInventoryIndex());
      assertEquals(38, ArmorSlot.CHESTPLATE.getInventoryIndex());
      assertEquals(37, ArmorSlot.LEGGINGS.getInventoryIndex());
      assertEquals(36, ArmorSlot.BOOTS.getInventoryIndex());
   }

   @Test
   void armorIndicesCountUpFromTheBoots() {
      assertEquals(3, ArmorSlot.HELMET.getArmorIndex());
      assertEquals(2, ArmorSlot.CHESTPLATE.getArmorIndex());
      assertEquals(1, ArmorSlot.LEGGINGS.getArmorIndex());
      assertEquals(0, ArmorSlot.BOOTS.getArmorIndex());
   }

   @Test
   void containerSlotsMirrorTheArmorIndexInThePlayerScreen() {
      assertEquals(5, ArmorSlot.HELMET.getContainerSlot());
      assertEquals(6, ArmorSlot.CHESTPLATE.getContainerSlot());
      assertEquals(7, ArmorSlot.LEGGINGS.getContainerSlot());
      assertEquals(8, ArmorSlot.BOOTS.getContainerSlot());
   }

   @Test
   void inventoryIndexIsAlwaysThirtySixPlusTheArmorIndex() {
      for (ArmorSlot slot : ArmorSlot.values()) {
         assertEquals(36 + slot.getArmorIndex(), slot.getInventoryIndex(), slot.name());
      }
   }

   @Test
   void everyIndexIsUniquePerSlot() {
      Set<Integer> inventory = new HashSet<>();
      Set<Integer> armor = new HashSet<>();
      Set<Integer> container = new HashSet<>();
      for (ArmorSlot slot : ArmorSlot.values()) {
         inventory.add(slot.getInventoryIndex());
         armor.add(slot.getArmorIndex());
         container.add(slot.getContainerSlot());
      }
      assertEquals(4, inventory.size());
      assertEquals(4, armor.size());
      assertEquals(4, container.size());
   }
}
