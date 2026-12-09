package dev.oxygen.mixin;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LocalPlayer.class)
public interface LocalPlayerAccessor {
   @Accessor("lastOnGround")
   boolean lastOnGround();

   @Accessor("yRotLast")
   float lastYaw();

   @Invoker("modifyInput")
   Vec2 oxygen$applyMovementSpeedFactors(Vec2 input);

   @Accessor("positionReminder")
   void oxygen$setTicksSinceLastPositionPacketSent(int positionReminder);

   @Accessor("positionReminder")
   int oxygen$getTicksSinceLastPositionPacketSent();

   @Accessor("lastSentInput")
   void oxygen$setLastPlayerInput(Input lastSentInput);

   @Accessor("wasSprinting")
   void oxygen$setLastSprinting(boolean wasSprinting);
}
