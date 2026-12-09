package dev.oxygen.mixin;

import dev.oxygen.client.utils.inventory.PalettedContainerAccess;
import dev.oxygen.client.utils.inventory.PalettedContainerDataAccess;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainer.Data;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(PalettedContainer.class)
public class PalettedContainerMixin implements PalettedContainerAccess {
   @Shadow
   private volatile Data data;

   @Override
   public PalettedContainerDataAccess oxygen$data() {
      return (PalettedContainerDataAccess)(Object)this.data;
   }
}
