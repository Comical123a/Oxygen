package dev.oxygen.client.gui.screens;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.gui.components.TradeEditorPanel;
import dev.oxygen.client.render.GuiDrawUtils;
import dev.oxygen.client.utils.inventory.TradeDefinition;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

public class TradeEditorScreen extends ClientScreen {
   private final TradeEditorPanel editorPanel;
   private ItemStack tooltipStack;

   public TradeEditorScreen(String tradeName) {
      TradeDefinition trade = ClientContext.tradeRegistry
         .createDefault(tradeName);
      this.editorPanel = new TradeEditorPanel(this, trade, "Create");
      this.getPanels()
         .add(this.editorPanel);
   }

   public TradeEditorScreen(TradeDefinition trade) {
      this.editorPanel = new TradeEditorPanel(this, trade, "Edit");
      this.getPanels()
         .add(this.editorPanel);
   }

   @Override
   public void renderContents(
      GuiGraphicsExtractor graphics, PoseStack poseStack, int mouseX, int mouseY, float partialTick
   ) {
      GuiDrawUtils.flush();
      if (this.tooltipStack != null) {
         graphics.setTooltipForNextFrame(
            ClientAccess.oxygenMinecraft.font,
            this.tooltipStack,
            mouseX,
            mouseY
         );
      }

      this.tooltipStack = null;
   }

   public void setTooltipStack(ItemStack stack) {
      this.tooltipStack = stack;
   }

}
