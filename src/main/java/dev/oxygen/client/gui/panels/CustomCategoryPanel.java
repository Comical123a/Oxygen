package dev.oxygen.client.gui.panels;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.gui.ClickGuiStyle;
import dev.oxygen.client.gui.screens.ClientScreen;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.render.GuiScaleUtils;

public class CustomCategoryPanel extends ModuleCategoryPanel {

   public CustomCategoryPanel(ModuleCategory category) {
      super(category, 164, ClickGuiStyle.CUSTOM);
   }

   @Override
   public void setDragging(boolean requestedDragging) {
      super.setDragging(false);
   }

   @Override
   protected int getHeightLimit() {
      float guiScale = 1.0F;
      if (ClientAccess.oxygenMinecraft.gui.screen() instanceof ClientScreen clientScreen
         && clientScreen.getGuiScale() > 0.0F) {
         guiScale = clientScreen.getGuiScale();
      }

      int scaledHeight = (int)(GuiScaleUtils.getBaseScaledHeight() / guiScale);
      return Math.max(
         60,
         scaledHeight - this.getY() - 18
      );
   }
}
