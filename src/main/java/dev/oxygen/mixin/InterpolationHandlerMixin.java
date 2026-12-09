package dev.oxygen.mixin;

import dev.oxygen.client.ClientContext;
import dev.oxygen.client.modules.render.NoRenderModule;
import net.minecraft.world.entity.AbstractInterpolationHandler;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.PositionPath;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractInterpolationHandler.class)
public abstract class InterpolationHandlerMixin {
   private static final NoRenderModule noRenderModule = ClientContext.getModule(NoRenderModule.class);

   @Inject(
      method = "interpolateTo(Lnet/minecraft/world/entity/PositionPath;FFZ)Z",
      at = @At("HEAD"),
      cancellable = true
   )
   private void suppressEntityInterpolation(
      PositionPath path, float yaw, float pitch, boolean setRotation, CallbackInfoReturnable<Boolean> callback
   ) {
      if (noRenderModule.isToggled() && noRenderModule.interpolationSetting.getValue()) {
         // Returning false tells Entity#moveOrInterpolateTo to snap to the path end instead of interpolating.
         ((InterpolationHandler) (Object) this).cancel();
         callback.setReturnValue(false);
      }
   }
}
