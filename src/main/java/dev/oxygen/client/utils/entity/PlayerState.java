package dev.oxygen.client.utils.entity;

import dev.oxygen.client.settings.options.SocialRole;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public interface PlayerState {
   void oxygen$setRole(SocialRole role);

   boolean oxygen$isNextToWall();

   SocialRole oxygen$getRole();

   boolean oxygen$wasCrawling();

   default float getItemUseProgress(ItemStack stack, LivingEntity entity) {
      float elapsedMillis = (float)(System.currentTimeMillis() - oxygen$getLastEatingTime());
      return elapsedMillis / (stack.getUseDuration(entity) * 50.0F + 50.0F);
   }

   float oxygen$getHealthFactor();

   long oxygen$getLastEatingTime();

   int oxygen$getLastAttackedTicksServer();

   void oxygen$resetLastAttackedServer();
}
