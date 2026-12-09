package dev.oxygen.client.gui.components;

import dev.oxygen.client.gui.panels.Panel;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.gui.screens.TradeManagerScreen;
import dev.oxygen.client.gui.screens.TradeEditorScreen;
import dev.oxygen.client.gui.components.ActionButtonComponent;
import dev.oxygen.client.gui.CloseState;
import dev.oxygen.client.gui.components.StringSettingComponent;
import dev.oxygen.client.settings.Setting;
import dev.oxygen.client.settings.StringSetting;

public class CreateTradePanel extends Panel implements ClientAccess {
   private final StringSetting nameSetting = new StringSetting("Name", "");
   private final TradeManagerScreen managerScreen;

   public CreateTradePanel(TradeManagerScreen screen) {
      super("Trade");
      this.setX(
         this.getX()
            + this.getWidth()
            + 4
      );
      this.managerScreen = screen;
      this.registerChild(
         new StringSettingComponent(
            this,
            CloseState.ALWAYS_OPEN,
            this.nameSetting
         )
      );
      this.registerChild(
         new ActionButtonComponent(this, "Create", this::createTrade)
      );
   }

   private void createTrade() {
      if (!(this.nameSetting.getValue()).isBlank()) {
         TradeEditorScreen editorScreen = new TradeEditorScreen(
            this.nameSetting.getValue()
         );
         editorScreen.setParentScreen(
            this.managerScreen
         );
         ClientAccess.oxygenMinecraft.gui.setScreen(editorScreen);
      }
   }

}
