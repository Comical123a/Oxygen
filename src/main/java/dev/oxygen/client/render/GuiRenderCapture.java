package dev.oxygen.client.render;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Holds the {@link GuiGraphicsExtractor} created during the 26.3 GUI extract phase so
 * immediate-mode HUD rendering can reuse its pose stack and dimensions during the draw
 * phase, after {@code GuiRenderer#render} has consumed the vanilla GUI render state.
 */
public final class GuiRenderCapture {
   private static GuiGraphicsExtractor graphics;

   public static void set(GuiGraphicsExtractor value) {
      graphics = value;
   }

   public static GuiGraphicsExtractor get() {
      return graphics;
   }

   private GuiRenderCapture() {
   }
}
