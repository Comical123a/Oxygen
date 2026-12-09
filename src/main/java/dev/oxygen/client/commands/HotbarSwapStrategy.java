package dev.oxygen.client.commands;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.utils.inventory.InventoryUtils;

import net.minecraft.world.item.Item;

public class HotbarSwapStrategy implements ActionSwapStrategy {

   @Override
   public SwapSlots findSlots(Item[] items) {
      int sourceSlot = InventoryUtils.findHotbarSlot(items);

      return new SwapSlots(sourceSlot, ClientAccess.oxygenMinecraft.player.getInventory().getSelectedSlot());
   }

   @Override
   public void apply(SwapSlots slots) {
      InventoryUtils.selectHotbarSlot(slots.sourceSlot());
   }

   @Override
   public void undo(SwapSlots slots) {
      InventoryUtils.selectHotbarSlot(slots.targetSlot());
   }

}
