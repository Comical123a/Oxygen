package dev.oxygen.client.modules.player;

import java.util.Set;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.events.EventHandler;
import dev.oxygen.client.events.LocalPlayerTickEvent;
import dev.oxygen.client.gui.screens.ShulkerPreviewScreen;
import dev.oxygen.client.managers.InventoryStateManager;
import dev.oxygen.client.utils.ElapsedTimer;
import dev.oxygen.client.utils.inventory.InventoryUtils;
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.settings.BooleanSetting;
import dev.oxygen.client.settings.EnumSetting;
import dev.oxygen.client.settings.NumberSetting;
import dev.oxygen.client.settings.RegistrySetSetting;
import dev.oxygen.client.settings.Setting;
import dev.oxygen.client.settings.options.ListFilterMode;

import java.util.Iterator;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class InventoryCleanerModule extends Module {
   private final Setting<Set<Item>> itemsSetting;
   private final Setting<ListFilterMode> selectionSetting;
   private final Setting<Integer> delaySetting;
   private final Setting<Integer> frequencySetting;
   private final Setting<Boolean> offhandSetting;
   private final Setting<Boolean> containersSetting;
   private final Setting<Boolean> onlyUISetting;
   private final Setting<Boolean> ignoreHotbarSetting;
   private final ElapsedTimer cleaningTimer;

   @EventHandler(priority = 100)
   private void discardSelectedStacks(LocalPlayerTickEvent event) {
      int discardAttempts = 0;
      ElapsedTimer capturedTimer = this.cleaningTimer;
      long delayMillis = (this.delaySetting.getValue()).intValue();
      if (!capturedTimer.hasElapsed(delayMillis)) {
         return;
      }
      Boolean cleanContainers = this.containersSetting.getValue();
      if (!cleanContainers
         && ClientAccess.oxygenMinecraft.player.inventoryMenu
            != ClientAccess.oxygenMinecraft.player.containerMenu) {
         return;
      }
      Screen screen = ClientAccess.oxygenMinecraft.gui.screen();
      boolean supportedScreen = screen instanceof InventoryScreen || screen instanceof ContainerScreen
         || (screen instanceof ShulkerBoxScreen && !(screen instanceof ShulkerPreviewScreen));
      if ((this.onlyUISetting.getValue()) && !supportedScreen) {
         return;
      }
      boolean playerInventoryMenu = false;
      int slotCountForHotbar = ClientAccess.oxygenMinecraft.player.containerMenu.slots.size();
      if (ClientAccess.oxygenMinecraft.player.containerMenu instanceof InventoryMenu) {
         slotCountForHotbar--;
         playerInventoryMenu = true;
      }

      Iterator<Slot> slots = ClientAccess.oxygenMinecraft.player.containerMenu.slots.iterator();

      while (slots.hasNext()) {
         Slot slot = slots.next();

         ItemStack stack = slot.getItem();
         InventoryStateManager capturedClickManager = ClientContext.inventoryStateManager;

         byte clickGateKind = 1;

         if (InventoryStateManager.wouldReachClickLimit(capturedClickManager, clickGateKind)) {
            break;
         }

         if (stack.isEmpty()) {
            continue;
         }
         ListFilterMode selectedPolicy = this.selectionSetting.getValue();

         Item selectedItem = stack.getItem();
         Setting<Set<Item>> itemsOption = this.itemsSetting;

         if (!ListFilterMode.matches(selectedPolicy, selectedItem, itemsOption)) {
            continue;
         }

         if (slot.index >= slotCountForHotbar - (9)) {
            if (slot.index != (45)) {
               if (this.ignoreHotbarSetting.getValue()) {
                  continue;
               }
            }
         }

         if (slot.index == (45)) {
            Boolean cleanOffhand = this.offhandSetting.getValue();
            if (!cleanOffhand) {
               continue;
            }
         }

         if (playerInventoryMenu) {
            if (slot.index >= (5)) {
               if (slot.index <= (8)) {
                  continue;
               }
            }

            if (slot.index == 0) {
               continue;
            }
         }

         ContainerInput clickType = ContainerInput.THROW;
         byte throwButton = 1;
         int throwSlot = slot.index;
         InventoryUtils.clickSlot(throwSlot, throwButton, clickType);
         capturedTimer = this.cleaningTimer;

         capturedTimer.reset();
         discardAttempts++;
         Integer frequency = this.frequencySetting.getValue();
         if (discardAttempts >= frequency) {
            break;
         }
      }
   }

   public InventoryCleanerModule() {
      super("InventoryCleaner", "Gets rid of the selected items in your inventory.", ModuleCategory.PLAYER, new String[0]);
      DefaultedRegistry itemRegistry = BuiltInRegistries.ITEM;
      Item[] defaultItems = new Item[0];
      this.itemsSetting = this.add(new RegistrySetSetting<>("Items", itemRegistry, (Object[]) defaultItems));
      this.selectionSetting = this.add(new EnumSetting<>("Selection", ListFilterMode.WHITELIST));
      this.delaySetting = this.add(new NumberSetting<>("Delay", 100, 0, 1000).withUnit("ms"));
      this.frequencySetting = this.add(new NumberSetting<>("Frequency", 1, 1, 4));
      this.offhandSetting = this.add(new BooleanSetting("Offhand", false));
      this.containersSetting = this.add(new BooleanSetting("Containers", false));
      this.onlyUISetting = this.add(new BooleanSetting("OnlyUI", false));
      this.ignoreHotbarSetting = this.add(new BooleanSetting("IgnoreHotbar", true));
      this.cleaningTimer = new ElapsedTimer();
   }
}
