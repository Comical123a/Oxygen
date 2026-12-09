package dev.oxygen.client.gui;

import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.modules.client.UIModule;
import java.awt.Color;

/**
 * Shared palettes for the non-default ClickGUI layouts. The default layout keeps using the
 * colours configured through {@link UIModule}.
 */
public final class ClickGuiTheme {
   public static final Color METEOR_BODY = new Color(16, 16, 18, 238);
   public static final Color METEOR_BORDER = new Color(4, 4, 6, 235);
   public static final Color METEOR_TEXT = new Color(226, 226, 230);
   public static final Color METEOR_MUTED_TEXT = new Color(158, 158, 166);
   public static final Color METEOR_ROW = new Color(255, 255, 255, 6);
   public static final Color CUSTOM_BODY = new Color(17, 19, 28, 248);
   public static final Color CUSTOM_SIDEBAR = new Color(12, 14, 21, 250);
   public static final Color CUSTOM_HEADER = new Color(22, 25, 37, 250);
   public static final Color CUSTOM_BORDER = new Color(54, 59, 80, 220);
   public static final Color CUSTOM_TEXT = new Color(196, 202, 218);
   public static final Color CUSTOM_ROW = new Color(255, 255, 255, 5);
   public static final Color CUSTOM_SEARCH = new Color(255, 255, 255, 10);

   private ClickGuiTheme() {
   }

   public static Color meteorCategory(ModuleCategory category) {
      return switch (category) {
         case COMBAT -> new Color(219, 68, 76);
         case MISC -> new Color(70, 184, 116);
         case RENDER -> new Color(126, 105, 226);
         case MOVEMENT -> new Color(66, 150, 224);
         case PLAYER -> new Color(224, 158, 66);
         case EXPLOIT -> new Color(219, 92, 158);
         case CLIENT -> new Color(118, 132, 158);
         case HUD -> new Color(82, 186, 193);
      };
   }

   public static Color customAccent() {
      UIModule uiModule = UIModule.INSTANCE;
      if (uiModule == null || uiModule.customAccentSetting == null) {
         return new Color(124, 111, 255);
      }
      return uiModule.customAccentSetting.getValue();
   }
}
