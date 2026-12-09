package dev.oxygen.mixin;

import dev.oxygen.client.ClientContext;
import dev.oxygen.client.managers.ModuleRegistry;
import dev.oxygen.client.modules.render.NoRenderModule;
import net.minecraft.client.resources.model.sprite.Material;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * 26.3 bakes item render types into {@code BakedQuad.MaterialInfo}; {@code Material}
 * no longer exposes a per-frame {@code renderType}. The translucent-hand material
 * override therefore has to move to the item submission path.
 */
@Mixin(Material.class)
public class MaterialMixin {
   private static NoRenderModule noRenderModule = ClientContext.getModule(NoRenderModule.class);

   @Unique
   private static void oxygen$bindMaterialModules(ModuleRegistry moduleRegistry) {
      noRenderModule = (NoRenderModule)moduleRegistry.getModule(
         NoRenderModule.class
      );
   }
}
