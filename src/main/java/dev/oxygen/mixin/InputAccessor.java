package dev.oxygen.mixin;

import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Input.class)
public interface InputAccessor {
   @Mutable
   @Accessor("shift")
   void oxygen$setSneak(boolean shift);

   @Mutable
   @Accessor("sprint")
   void oxygen$setSprint(boolean sprint);

   @Mutable
   @Accessor("jump")
   void oxygen$setJump(boolean jump);

   @Mutable
   @Accessor("forward")
   void oxygen$setForward(boolean forward);

   @Mutable
   @Accessor("backward")
   void oxygen$setBack(boolean backward);

   @Mutable
   @Accessor("left")
   void oxygen$setLeft(boolean left);

   @Mutable
   @Accessor("right")
   void oxygen$setRight(boolean right);
}
