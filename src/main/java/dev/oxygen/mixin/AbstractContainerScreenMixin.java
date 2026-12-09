package dev.oxygen.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import dev.oxygen.client.events.AbstractContainerScreenEvent;
import dev.oxygen.client.events.AbstractContainerScreenRenderTooltipEvent;
import dev.oxygen.client.modules.misc.ChestSearchBarModule;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.utils.inventory.ContainerTooltipComponent;
import dev.oxygen.client.access.TooltipComponentCapture;
import dev.oxygen.client.utils.KeyUtils;
import dev.oxygen.client.utils.inventory.ChestSearchController;
import dev.oxygen.client.modules.player.InventoryTweaksModule;
import dev.oxygen.client.modules.render.TooltipsModule;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(AbstractContainerScreen.class)
public class AbstractContainerScreenMixin implements ClientAccess {
   private static final ChestSearchBarModule oxygen$chestSearchBar = ClientContext.getModule(ChestSearchBarModule.class);
   private static final TooltipsModule oxygen$tooltips = ClientContext.getModule(TooltipsModule.class);
   private static final InventoryTweaksModule oxygen$inventoryTweaks = ClientContext.getModule(InventoryTweaksModule.class);
   @Shadow
   @Nullable
   protected Slot hoveredSlot;
   @Unique
   private int oxygen$mouseX;
   @Unique
   private int oxygen$mouseY;
   @Unique
   private int oxygen$tooltipX;
   @Unique
   private int oxygen$tooltipY;
   @Unique
   private Slot oxygen$cachedHoveredSlot;
   @Unique
   private MapItemSavedData oxygen$slotMapData;
   @Unique
   private int oxygen$slotMapId;
   @Unique
   private final AbstractContainerScreenEvent oxygen$containerScreenEvent = new AbstractContainerScreenEvent(
      (AbstractContainerScreen)(Object)this
   );

   @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
   public void oxygen$preventInventoryCloseDuringSearch(
      KeyEvent keyEvent, CallbackInfoReturnable<Boolean> callback
   ) {
      if (oxygen$chestSearchBar != null
         && oxygen$chestSearchBar.isToggled()
         && ChestSearchController.searchBox != null
         && ChestSearchController.searchBox.isFocused()
         && ClientAccess.oxygenMinecraft.options.keyInventory.matches(keyEvent)) {
         callback.setReturnValue(true);
      }
   }

   @Inject(method = "tick", at = @At("HEAD"))
   private void oxygen$runContainerTickCallback(CallbackInfo callback) {
      this.oxygen$containerScreenEvent
         .runTickCallback();
   }

   @Inject(method = "renderTooltip", at = @At("HEAD"))
   private void oxygen$postContainerScreenEvent(
      GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo callback
   ) {
      this.oxygen$containerScreenEvent
         .setGraphics(graphics);
      this.oxygen$containerScreenEvent
         .setMouseX(mouseX);
      this.oxygen$containerScreenEvent
         .setMouseY(mouseY);
      ClientAccess.eventBus.post(
         this.oxygen$containerScreenEvent
      );
   }

   @Inject(method = "renderContents", at = @At("HEAD"))
   private void oxygen$captureHoveredSlotAndMouse(
      GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callback
   ) {
      if (!KeyUtils.isPhysicalKeyDown(342)) {
         this.oxygen$cachedHoveredSlot = this.hoveredSlot;
      }

      this.oxygen$mouseX = mouseX;
      this.oxygen$mouseY = mouseY;
   }

   @Inject(method = "getHoveredSlot", at = @At("HEAD"), cancellable = true)
   private void oxygen$useInspectedHoveredSlot(
      double mouseX, double mouseY, CallbackInfoReturnable<Slot> callback
   ) {
      if (this.oxygen$cachedHoveredSlot != null
         && oxygen$tooltips.shouldInspectContents(
            this.oxygen$cachedHoveredSlot.getItem()
         )) {
         callback.setReturnValue(this.oxygen$cachedHoveredSlot);
      }
   }

   @ModifyExpressionValue(method = "mouseClicked", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;hasClickedOutside(DDII)Z"))
   public boolean oxygen$keepInspectedClickInside(boolean originalInside) {
      return (this.oxygen$cachedHoveredSlot == null
         || !oxygen$tooltips.shouldInspectContents(this.oxygen$cachedHoveredSlot.getItem()))
         && originalInside;
   }

   @ModifyArgs(
      method = "mouseClicked",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ClickType;)V", ordinal = 1)
   )
   private void oxygen$useBundleInspectButton(Args arguments) {
      int mouseButton = arguments.<Integer>get(2);
      if (this.oxygen$cachedHoveredSlot != null
         && oxygen$tooltips.shouldInspectContents(
            this.oxygen$cachedHoveredSlot.getItem()
         )
         && mouseButton == 0
         && this.oxygen$cachedHoveredSlot
            .getItem()
            .is(ItemTags.BUNDLES)) {
         arguments.set(2, 1);
      }
   }

   @ModifyArgs(
      method = "mouseReleased",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ClickType;)V", ordinal = 9)
   )
   private void oxygen$swapBundleReleaseButton(Args arguments) {
      Slot slot = arguments.get(0);
      int mouseButton = arguments.<Integer>get(2);
      if (oxygen$inventoryTweaks.isToggled()
         && oxygen$inventoryTweaks.shouldSwapBundleClickButton(
            slot, mouseButton
         )) {
         arguments.set(
            2,
            mouseButton == 0 ? 1 : 0
         );
      }
   }

   @WrapWithCondition(
      method = "renderTooltip",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;Ljava/util/Optional;IILnet/minecraft/resources/Identifier;)V"
      )
   )
   private boolean oxygen$renderTooltipWithEvent(
      GuiGraphicsExtractor graphics, Font font, List text, Optional image, int tooltipX, int tooltipY, Identifier background
   ) {
      if (this.oxygen$cachedHoveredSlot != null
         && oxygen$tooltips.shouldInspectContents(
            this.oxygen$cachedHoveredSlot.getItem()
         )) {
         tooltipX = this.oxygen$tooltipX;
         tooltipY = this.oxygen$tooltipY;
      } else {
         this.oxygen$tooltipX = tooltipX;
         this.oxygen$tooltipY = tooltipY;
      }

      List components = TooltipComponentCapture.captureComponents(graphics, text, image);
      AbstractContainerScreenRenderTooltipEvent event = new AbstractContainerScreenRenderTooltipEvent(
         (Screen)(Object)this,
         components,
         tooltipX,
         tooltipY,
         this.oxygen$mouseX,
         this.oxygen$mouseY
      );
      ClientAccess.eventBus
         .post(event);
      if (!event.isCancelled()) {
         graphics.tooltip(
            font,
            event.getTooltipComponents(),
            tooltipX,
            tooltipY,
            DefaultTooltipPositioner.INSTANCE,
            null,
            false
         );
      }

      return false;
   }

   @Inject(method = "renderSlot", at = @At("HEAD"))
   private void oxygen$captureSlotMapData(
      GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo callback
   ) {
      this.oxygen$slotMapData = null;
      ItemStack stack = slot.getItem();
      if (stack.is(Items.FILLED_MAP)) {
         int mapId = stack.getOrDefault(DataComponents.MAP_ID, new MapId(-1)).id();
         if (mapId != -1) {
            this.oxygen$slotMapId = mapId;
            this.oxygen$slotMapData = ClientContext.mapDataCache
               .getMapData(stack, mapId);
         }
      }
   }

   @WrapWithCondition(method = "renderSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;renderItem(Lnet/minecraft/world/item/ItemStack;III)V"))
   private boolean oxygen$shouldRenderSlotItem(
      GuiGraphicsExtractor graphics, ItemStack stack, int itemX, int itemY, int seed
   ) {
      return !oxygen$tooltips.isToggled()
         || !oxygen$tooltips.mapOverlaySetting.getValue()
         || this.oxygen$slotMapData == null;
   }

   @WrapWithCondition(
      method = "renderSlot",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V")
   )
   private boolean oxygen$renderMapOverlay(
      GuiGraphicsExtractor graphics, Font font, ItemStack stack, int itemX, int itemY, String countText, @Local(argsOnly = true) Slot slot
   ) {
      if (!oxygen$tooltips.isToggled() || !oxygen$tooltips.mapOverlaySetting.getValue() || this.oxygen$slotMapData == null) {
         return true;
      }
      ContainerTooltipComponent.renderMapOverlay(
         graphics,
         this.oxygen$slotMapData,
         this.oxygen$slotMapId,
         itemX,
         itemY
      );
      if (!KeyUtils.isPhysicalKeyDown(342)) {
         graphics.itemDecorations(font, stack, itemX, itemY);
      }

      return false;
   }
}
