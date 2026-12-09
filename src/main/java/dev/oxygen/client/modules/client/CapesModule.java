package dev.oxygen.client.modules.client;

import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.settings.EnumSetting;
import dev.oxygen.client.settings.NamedEntry;
import net.minecraft.core.ClientAsset.ResourceTexture;
import net.minecraft.core.ClientAsset.Texture;
import net.minecraft.resources.Identifier;

public final class CapesModule extends Module {
   private final EnumSetting<Cape> capeSetting;

   public CapesModule() {
      super("Capes", "Displays a cape on your player.", ModuleCategory.CLIENT);
      this.capeSetting = this.add(new EnumSetting<>("Cape", Cape.OXYGEN));
   }

   public Texture getCapeTexture() {
      return this.capeSetting.getValue().texture;
   }

   private enum Cape implements NamedEntry {
      OXYGEN("Oxygen", "oxygen.png"),
      PEPSI("Pepsi", "pepsi.png"),
      SUCKMY("SuckMy", "suckmy.png");

      private final String displayName;
      private final ResourceTexture texture;

      Cape(String displayName, String fileName) {
         this.displayName = displayName;
         Identifier textureId = Identifier.fromNamespaceAndPath("oxygen", "capes/" + fileName);
         this.texture = new ResourceTexture(textureId, textureId);
      }

      @Override
      public String getName() {
         return this.displayName;
      }
   }
}
