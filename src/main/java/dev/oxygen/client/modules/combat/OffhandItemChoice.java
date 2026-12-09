package dev.oxygen.client.modules.combat;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.utils.inventory.InventoryUtils;
import dev.oxygen.client.managers.ModuleRegistry;
import dev.oxygen.client.modules.exploit.XCarryModule;
import dev.oxygen.client.settings.NamedEntry;

import java.util.Set;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum OffhandItemChoice implements ClientAccess, NamedEntry {
   Totem("Totem", Items.TOTEM_OF_UNDYING),
   Crystal("Crystal", Items.END_CRYSTAL),
   Gapple("Gapple", Items.GOLDEN_APPLE) {
      @Override
      public Item getItem(boolean useCrapple) {
         return useCrapple ? super.getItem(true) : Items.ENCHANTED_GOLDEN_APPLE;
      }
   },
   Custom("Custom", Items.SHIELD) {
      @Override
      public Item getItem(boolean useCrapple) {
         return (OffhandItemChoice.offhandModule.customSetting.getValue()).stream().findAny().orElse(null);
      }
   };

   private static XCarryModule xCarryModule = (XCarryModule)ClientContext.getModule(XCarryModule.class);
   private static OffhandModule offhandModule = (OffhandModule)ClientContext.getModule(OffhandModule.class);
   private final String displayName;
   private final Item defaultItem;

   @Override
   public String getName() {
      return this.displayName;
   }

   OffhandItemChoice(String displayName, Item defaultItem) {
      this.displayName = displayName;
      this.defaultItem = defaultItem;
   }

   public Item getItem(boolean useCrapple) {
      return this.defaultItem;
   }

   public int findContainerSlot(boolean useCrapple) {
      Item itemToFind = this.getItem(useCrapple);
      if (itemToFind == null) return -1;

      if (ClientAccess.oxygenMinecraft.player.getOffhandItem().is(itemToFind)) return -1;
      if (ClientAccess.oxygenMinecraft.gui.screen() instanceof ShulkerBoxScreen || ClientAccess.oxygenMinecraft.gui.screen() instanceof ContainerScreen) {
         NonNullList<Slot> containerSlots = ClientAccess.oxygenMinecraft.player.containerMenu.slots;
         for (Slot slot : containerSlots) {
            ItemStack slotStack = slot.getItem();
            if (slotStack.is(itemToFind)) return slot.index;
         }
      }
      boolean includeXCarry = xCarryModule.isToggled();
      return InventoryUtils.findMenuSlot(itemToFind, includeXCarry);
   }

   public static void bindModuleRegistry(ModuleRegistry modules) {
      xCarryModule = (XCarryModule)modules.getModule(
         XCarryModule.class
      );
      offhandModule = (OffhandModule)modules.getModule(
         OffhandModule.class
      );
   }
}
