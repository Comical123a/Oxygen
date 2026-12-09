package dev.oxygen.mixin;

import dev.oxygen.client.managers.ModuleRegistry;
import net.minecraft.world.level.block.SlimeBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(SlimeBlock.class)
public interface SlimeBlockModuleBindings {
   @Invoker(value = "oxygen$bindSlimeBlockModules", remap = false)
   static void bind(ModuleRegistry registry) {
      throw new AssertionError("Mixin invoker was not applied");
   }
}
