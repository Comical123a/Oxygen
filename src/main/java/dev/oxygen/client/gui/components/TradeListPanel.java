package dev.oxygen.client.gui.components;

import dev.oxygen.client.gui.panels.Panel;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.gui.screens.TradeManagerScreen;
import dev.oxygen.client.gui.components.ActionButtonComponent;
import dev.oxygen.client.utils.inventory.TradeDefinition;
import dev.oxygen.client.render.TradePanelRequest;

import java.util.List;

public class TradeListPanel extends Panel {
   private final TradeManagerScreen managerScreen;

   public TradeListPanel(TradeManagerScreen screen) {
      super("List");
      this.managerScreen = screen;
      this.refreshTrades();
   }

   @Override
   public void init() {
      super.init();
      this.refreshTrades();
   }

   public void refreshTrades() {
      this.getChildren()
         .clear();

      for (Object registeredEntry : (List)ClientContext.tradeRegistry
         .getRegistry()) {
         TradeDefinition registeredTrade = (TradeDefinition)registeredEntry;
         this.registerChild(
            new ActionButtonComponent(this, registeredTrade.name(), () -> this.selectTrade(registeredTrade))
         );
      }

      this.updateLayout();
   }

   private void selectTrade(TradeDefinition selectedTrade) {
      this.managerScreen
         .requestPanelChange(
            TradePanelRequest.forEdit(
               selectedTrade
            )
         );
   }

}
