package dev.oxygen.client.commands;

public record SwapSlots(
   int sourceSlot,
   int targetSlot
) {

   public boolean isInvalid() {
      return this.sourceSlot == -1
         || this.targetSlot == -1;
   }

   public static final SwapSlots INVALID = new SwapSlots(-1, -1);

}
