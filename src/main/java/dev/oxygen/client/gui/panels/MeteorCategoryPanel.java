package dev.oxygen.client.gui.panels;

import dev.oxygen.client.gui.ClickGuiStyle;
import dev.oxygen.client.modules.ModuleCategory;

public class MeteorCategoryPanel extends ModuleCategoryPanel {
   private int heightLimit = -1;

   public MeteorCategoryPanel(ModuleCategory category) {
      super(category, 94, ClickGuiStyle.METEOR);
   }

   public void setHeightLimit(int heightLimit) {
      this.heightLimit = heightLimit;
   }

   @Override
   protected int getHeightLimit() {
      return this.heightLimit > 0 ? this.heightLimit : super.getHeightLimit();
   }
}
