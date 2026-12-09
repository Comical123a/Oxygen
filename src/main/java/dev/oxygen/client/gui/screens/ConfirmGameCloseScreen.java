package dev.oxygen.client.gui.screens;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.mixin.GuiAccessor;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;

public class ConfirmGameCloseScreen extends ConfirmScreen {
   public ConfirmGameCloseScreen() {
      super(
         new CloseConfirmationHandler(),
         Component.literal("Confirm Game Close"),
         Component.literal("Are you sure that you want to close minecraft?")
      );
   }

   private static final class CloseConfirmationHandler implements BooleanConsumer, ClientAccess {
      @Override
      public void accept(boolean confirmed) {
         if (!((GuiAccessor)ClientAccess.oxygenMinecraft.gui).oxygen$isDisconnecting()) {
            Minecraft client = ClientAccess.oxygenMinecraft;
            client.gui.setScreen(null);
         }

         if (confirmed) {
            Minecraft client = ClientAccess.oxygenMinecraft;
            client.exitWorldAndClose();
         } else {
            Minecraft client = ClientAccess.oxygenMinecraft;
            long windowHandle = (client.getWindow()).handle();
         }
      }
   }
}
