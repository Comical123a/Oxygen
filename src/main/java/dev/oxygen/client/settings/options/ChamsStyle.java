package dev.oxygen.client.settings.options;

import dev.oxygen.client.render.ChamsColorProvider;
import dev.oxygen.client.modules.render.ChamsModule;
import dev.oxygen.client.settings.NamedEntry;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import net.minecraft.world.entity.Entity;
public enum ChamsStyle implements ChamsColorProvider, NamedEntry {
   BOTH("Both"),
   FILL("Fill") {
      @Override
      public Color[] getColors(ChamsModule chams) {
         return new Color[]{TRANSPARENT_COLOR, chams.fillSetting.getValue()};
      }
   },
   LINE("Line") {
      @Override
      public Color[] getColors(ChamsModule chams) {
         Color[] colors = new Color[2];
         colors[0] = chams.outlineSetting.getValue();
         colors[1] = TRANSPARENT_COLOR;
         return colors;
      }
   },
   PLAIN("Plain") {
      @Override
      public void renderEntity(
         ChamsModule chams, Entity entity, PoseStack poseStack
      ) {
      }
   },
   OFF("Off");
   private final String displayName;

   @Override
   public String getName() {
      return this.displayName;
   }
   ChamsStyle(String displayName) {
      this.displayName = displayName;
   }
   @Override
   public boolean isEnabled() {
      return this != OFF;
   }
}
