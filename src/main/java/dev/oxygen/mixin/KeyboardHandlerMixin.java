package dev.oxygen.mixin;

import dev.oxygen.client.modules.misc.BetterChatModule;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.events.InputPressEvent;
import dev.oxygen.client.events.KeyboardHandlerCharTypedEvent;
import dev.oxygen.client.gui.components.StringSettingComponent;
import dev.oxygen.client.gui.screens.ClickGuiScreen;
import dev.oxygen.client.modules.Keybind;
import dev.oxygen.client.modules.client.UIModule;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {
   @Shadow
   @Final
   private Minecraft minecraft;

   @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
   private void openClickGuiFromChat(
      long windowHandle, int action, KeyEvent keyEvent, CallbackInfo callback
   ) {
      if (action != 1 || !(this.minecraft.gui.screen() instanceof ChatScreen)) {
         return;
      }

      UIModule uiModule = ClientContext.getModule(UIModule.class);
      Keybind keybind = uiModule.getKeybind();
      if (!keybind.mouse() && keybind.code() == keyEvent.key()) {
         uiModule.toggle();
         callback.cancel();
      }
   }

   @Inject(method = "keyPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;set(Lcom/mojang/blaze3d/platform/InputConstants$Key;Z)V", shift = Shift.BEFORE), cancellable = true)
   private void postKeyPressEvent(
      long windowHandle, int action, KeyEvent keyEvent, CallbackInfo callback
   ) {
      if (keyEvent.key() >= 0 && this.minecraft.gui.screen() == null && action == 1) {
         InputPressEvent event = new InputPressEvent(keyEvent.key(), false);
         ClientAccess.eventBus
            .post(event);
         if (event.isCancelled()) {
            callback.cancel();
         }
      }
   }

   @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
   public void postCharTypedEvent(
      long windowHandle, CharacterEvent characterEvent, CallbackInfo callback
   ) {
      if (windowHandle != this.minecraft.getWindow().handle()
         || this.minecraft.gui.overlay() != null) {
         return;
      }

      if (this.minecraft.gui.screen() instanceof ClickGuiScreen clickGui
         && clickGui.getEditingSetting() instanceof StringSettingComponent stringSetting) {
         stringSetting.charTyped(characterEvent.codepointAsString());
         callback.cancel();
         return;
      }

      if (this.minecraft.gui.screen() == null && windowHandle == this.minecraft.getWindow().handle()) {
         KeyboardHandlerCharTypedEvent event = new KeyboardHandlerCharTypedEvent(characterEvent.codepoint());
         ClientAccess.eventBus
            .post(event);
      }
   }

   @Inject(method = "handleDebugKeys", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;clearMessages(Z)V", shift = Shift.BEFORE))
   private void beginDebugChatClear(
      KeyEvent keyEvent, CallbackInfoReturnable<Boolean> callback
   ) {
      BetterChatModule.clearingChatFromDebugKey = true;
   }

   @Inject(method = "handleDebugKeys", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;clearMessages(Z)V", shift = Shift.AFTER))
   private void endDebugChatClear(
      KeyEvent keyEvent, CallbackInfoReturnable<Boolean> callback
   ) {
      BetterChatModule.clearingChatFromDebugKey = false;
   }
}
