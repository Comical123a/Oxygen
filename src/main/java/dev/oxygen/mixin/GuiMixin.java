package dev.oxygen.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.events.ScreenChangeEvent;
import dev.oxygen.client.gui.screens.ClientScreen;
import dev.oxygen.client.modules.player.NameProtectModule;
import dev.oxygen.client.render.GuiRenderCapture;
import dev.oxygen.client.render.RenderUtils;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {
   @Shadow
   private Screen screen;
   @Unique
   private Screen oxygen$previousScreen;

   @ModifyVariable(
      method = "extractRenderState",
      at = @At("STORE")
   )
   private GuiGraphicsExtractor captureGuiGraphics(GuiGraphicsExtractor graphics) {
      GuiRenderCapture.set(graphics);
      return graphics;
   }

   @Inject(
      method = "extractRenderState",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
         shift = Shift.BEFORE
      )
   )
   private void beforeScreenExtraction(
      DeltaTracker deltaTracker, boolean renderHud, boolean renderScreen,
      CallbackInfo callback, @Local GuiGraphicsExtractor graphics
   ) {
      NameProtectModule.replacementBypassed = true;
      if (this.screen instanceof ClientScreen clientScreen && clientScreen.hasMenuParent()) {
         clientScreen.getParentScreen()
            .extractRenderStateWithTooltipAndSubtitles(
               graphics,
               -99,
               -99,
               RenderUtils.getPartialTick()
            );
      }
   }

   @Inject(
      method = "extractRenderState",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
         shift = Shift.AFTER
      )
   )
   private void afterScreenExtraction(
      DeltaTracker deltaTracker, boolean renderHud, boolean renderScreen,
      CallbackInfo callback
   ) {
      NameProtectModule.replacementBypassed = false;
   }

   @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
   private void postBeforeScreenChange(Screen newScreen, CallbackInfo callback) {
      this.oxygen$previousScreen = this.screen;
      ScreenChangeEvent.Before event = new ScreenChangeEvent.Before(
         this.oxygen$previousScreen, newScreen
      );
      ClientAccess.eventBus
         .post(event);
      if (event.isCancelled()) {
         callback.cancel();
      }
   }

   @Inject(
      method = "setScreen",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;init(II)V", shift = Shift.AFTER),
      cancellable = true
   )
   private void postAfterScreenInit(Screen newScreen, CallbackInfo callback) {
      ScreenChangeEvent.AfterInit event = new ScreenChangeEvent.AfterInit(
         this.oxygen$previousScreen, newScreen
      );
      ClientAccess.eventBus
         .post(event);
      if (event.isCancelled()) {
         callback.cancel();
      }
   }
}
