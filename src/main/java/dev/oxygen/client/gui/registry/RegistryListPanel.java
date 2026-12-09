package dev.oxygen.client.gui.registry;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.gui.panels.Panel;

class RegistryListPanel extends Panel {

   public RegistryListPanel(String title) {
      super(title);
   }

   @Override
   protected int getHeightLimit() {
      return ClientAccess.oxygenMinecraft.getWindow().getGuiScaledHeight() / 2 + 10;
   }

}
