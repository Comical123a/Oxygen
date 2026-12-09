package dev.oxygen.client.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.access.ChatLineAccess;
import dev.oxygen.client.managers.ConfigurationManager;
import dev.oxygen.client.access.VisibleChatLinesAccess;
import dev.oxygen.client.managers.CommandRegistry;
import dev.oxygen.client.managers.ModuleRegistry;
import dev.oxygen.client.modules.Keybind;
import dev.oxygen.client.modules.Module;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import java.nio.ByteBuffer;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;

public final class PanicCommand extends Command {
   public static boolean unloaded;
   private static final String HIDDEN_PREFIX = "ㅤ";

   static {
      unloaded = false;
   }

   public PanicCommand() {
      super("panic");
   }

   private void unload() {
      ConfigurationManager configuration = ClientContext.configurationManager;
      configuration.save();
      unloaded = true;
      String previousPrefix = CommandRegistry.getPrefix();
      CommandRegistry.setPrefix(HIDDEN_PREFIX);
      ModuleRegistry modules = ClientContext.moduleRegistry;
      Iterator moduleIterator = ((List)modules.getRegistry()).iterator();

      while (moduleIterator.hasNext()) {
         Module module = (Module)moduleIterator.next();
         Function<Keybind, Keybind> unbind = binding -> {
            return binding.withCode(-1);
         };
         module.modifyKeybind(unbind);
         if (module.isToggled()) {
            module.toggle();
         }
      }

      Gui recentChatGui = ClientAccess.oxygenMinecraft.gui;
      ChatComponent recentChat = recentChatGui.hud.getChat();
      recentChat.getRecentChat().removeIf((Predicate<String>)message -> message.startsWith(previousPrefix));
      Gui visibleChatGui = ClientAccess.oxygenMinecraft.gui;
      ((VisibleChatLinesAccess)visibleChatGui.hud.getChat()).getVisible().removeIf((Predicate<Line>)line -> {
         ChatLineAccess access = (ChatLineAccess)(Object)line;
         if (access.getSignature() != null) {
            MessageSignature signature = access.getSignature();
            ByteBuffer signatureBytes = signature.asByteBuffer();
            if (signatureBytes.getInt() < 0) {
               return true;
            }
         }
         return false;
      });
      Gui remainingChatGui = ClientAccess.oxygenMinecraft.gui;
      ChatComponent remainingChat = remainingChatGui.hud.getChat();
      remainingChat.getRecentChat().removeIf((Predicate<String>)message -> message.startsWith(previousPrefix));
   }

   @Override
   public void exec(LiteralArgumentBuilder builder) {
      com.mojang.brigadier.Command<Object> command = context -> {
         this.scheduleRotationTask(() -> {
            Minecraft minecraft = ClientAccess.oxygenMinecraft;
            ConfirmScreen confirmationScreen = new ConfirmScreen(
               (BooleanConsumer)(confirmed -> {
                  if (confirmed) {
                     this.unload();
                  }
                  Minecraft currentMinecraft = ClientAccess.oxygenMinecraft;
                  currentMinecraft.gui.setScreen(null);
               }),
               Component.literal("Unload the client."),
               Component.literal("Continue?")
            );
            minecraft.gui.setScreen(confirmationScreen);
         });
         return 1;
      };
      builder.executes(command);
   }
}
