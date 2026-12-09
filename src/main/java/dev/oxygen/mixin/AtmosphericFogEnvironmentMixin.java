package dev.oxygen.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.render.ColorUtils;
import dev.oxygen.client.modules.render.SkyboxModule;
import java.awt.Color;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AtmosphericFogEnvironment.class)
public class AtmosphericFogEnvironmentMixin {
   private static final SkyboxModule skyboxModule = ClientContext.getModule(SkyboxModule.class);

   @ModifyReturnValue(method = "getBaseColor", at = @At("RETURN"))
   private Vector3fc blendConfiguredFogColor(Vector3fc originalColor) {
      // 26.3: FogEnvironment#getBaseColor returns a Vector3fc of unit RGB components instead of a packed ARGB int.
      if (skyboxModule.isToggled()
         && skyboxModule.isCurrentDimensionEnabled()) {
         Color configuredColor = skyboxModule.backgroundSetting.getValue();
         Color baseColor = new Color(
            Math.clamp(originalColor.x(), 0.0F, 1.0F),
            Math.clamp(originalColor.y(), 0.0F, 1.0F),
            Math.clamp(originalColor.z(), 0.0F, 1.0F)
         );
         Color blended = ColorUtils.blend(configuredColor, baseColor, configuredColor.getAlpha() / 255.0F);
         return new Vector3f(blended.getRed() / 255.0F, blended.getGreen() / 255.0F, blended.getBlue() / 255.0F);
      } else {
         return originalColor;
      }
   }
}
