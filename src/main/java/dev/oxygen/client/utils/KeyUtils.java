package dev.oxygen.client.utils;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.modules.Keybind;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.platform.Window;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.KeyEvent;

public final class KeyUtils implements ClientAccess {
   private static final Map<String, Integer> KEY_ALIASES;

   public static boolean isControlDown() {
      return isPhysicalKeyDown(InputConstants.KEY_LCONTROL);
   }

   public static Map<String, Integer> getKeyAliases() {
      return KEY_ALIASES;
   }

   public static boolean isAltDown() {
      return isPhysicalKeyDown(InputConstants.KEY_LALT);
   }

   private KeyUtils() {
   }

   static {
      KEY_ALIASES = Map.ofEntries(
         Map.entry("rshift", InputConstants.KEY_RSHIFT),
         Map.entry("rctrl", InputConstants.KEY_RCONTROL),
         Map.entry("ralt", InputConstants.KEY_RALT),
         Map.entry("shift", InputConstants.KEY_LSHIFT),
         Map.entry("alt", InputConstants.KEY_LALT),
         Map.entry("ctrl", InputConstants.KEY_LCONTROL),
         Map.entry("capslock", InputConstants.KEY_CAPSLOCK)
      );
   }

   public static String getKeyName(Keybind binding) {
      int keyCode = binding.code();

      boolean mouse = binding.mouse();
      return getKeyName(keyCode, mouse);
   }

   public static boolean isPhysicallyDown(KeyMapping mapping) {
      Key key = mapping.key;
      if (key.getType() == Type.MOUSE) {
         int button = key.getValue();

         return isPhysicalMouseButtonDown(button);
      } else {
         int keyCode = key.getValue();
         return isPhysicalKeyDown(keyCode);
      }
   }

   public static Keybind parseKeybind(String bindingText) {
      Locale rootLocale = Locale.ROOT;
      String lowerText = bindingText.toLowerCase(rootLocale);

      String mousePrefix = "mouse";
      if (lowerText.startsWith(mousePrefix)) {
         String digits = lowerText.substring(mousePrefix.length());

         try {
            int mouseButton = Integer.parseInt(digits);
            return Keybind.toggle(mouseButton, true);
         } catch (NumberFormatException malformedMouse) {
            throw new IllegalArgumentException("Unknown mouse key: " + digits);
         }
      } else {
         Map<String, Integer> aliases = KEY_ALIASES;
         Integer aliasCode = aliases.get(lowerText);
         if (aliasCode != null) {
            int aliasKeyCode = aliasCode;
            return Keybind.toggle(aliasKeyCode, false);
         } else {
            String normalizedKeyName = lowerText.replace("_", ".");
            String translationKey = "key.keyboard." + normalizedKeyName;
            Key key = InputConstants.getKey(translationKey);
            int resolvedCode = key.getValue();
            return Keybind.toggle(resolvedCode, false);
         }
      }
   }

   public static boolean isPhysicallyDown(Keybind binding) {
      if (binding.mouse()) {
         int button = binding.code();

         return isPhysicalMouseButtonDown(button);
      } else {
         int keyCode = binding.code();
         return isPhysicalKeyDown(keyCode);
      }
   }

   public static String getKeyName(int keyCode, boolean mouse) {
      if (keyCode < 0) {
         return "NONE";
      } else if (mouse) {
         return "MOUSE" + keyCode;
      } else {
         KeyEvent keyEvent = new KeyEvent(keyCode, 0, 0);
         Key key = InputConstants.getKey(keyEvent);
         String translationKey = key.getName();

         String displayName = translationKey.replaceAll("key.keyboard.", "").replace(".", "_");
         return displayName.toUpperCase();
      }
   }

   public static boolean isPhysicalMouseButtonDown(int button) {
      return isMouseDown(button);
   }

   /**
    * Polls the SDL mouse button mask (26.3 replaced the GLFW input backend with SDL).
    *
    * <p>SDL button numbers are 1-based ({@code LEFT = 1, MIDDLE = 2, RIGHT = 3}), and the
    * corresponding mask bit is {@code 1 << (button - 1)}.
    */
   public static boolean isMouseDown(int button) {
      if (button == 0) {
         // Pre-26.3 configs stored the GLFW left button as 0.
         button = InputConstants.MOUSE_BUTTON_LEFT;
      }
      if (button <= 0) {
         return false;
      }
      int mask = org.lwjgl.sdl.SDLMouse.SDL_GetMouseState(null, null);
      return (mask & (1 << (button - 1))) != 0;
   }

   public static boolean isPhysicalKeyDown(int keyCode) {
      return InputConstants.isKeyDown(keyCode);
   }

   public static boolean isShiftDown() {
      return isPhysicalKeyDown(InputConstants.KEY_LSHIFT);
   }

}
