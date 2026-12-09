package dev.oxygen.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
   @Accessor("useItemRemaining")
   void setItemUseTimeLeft(int useItemRemaining);

   @Accessor("swimAmount")
   void oxygen$setLeaningPitch(float swimAmount);

   @Accessor("swimAmount")
   float oxygen$getLeaningPitch();

   @Accessor("swimAmountO")
   float oxygen$getLastLeaningPitch();

   @Accessor("swimAmountO")
   void oxygen$setLastLeaningPitch(float swimAmountO);

   @Accessor("fallFlyTicks")
   void oxygen$setGlidingTicks(int fallFlyTicks);

   @Accessor("DATA_EFFECT_PARTICLES")
   static EntityDataAccessor oxygen$potion_swirls() {
      return null;
   }
}
