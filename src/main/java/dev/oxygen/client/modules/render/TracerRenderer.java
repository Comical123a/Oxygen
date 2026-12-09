package dev.oxygen.client.modules.render;

import dev.oxygen.client.ClientAccess;

import com.mojang.blaze3d.vertex.PoseStack;

public abstract class TracerRenderer implements ClientAccess {
   protected final TracersModule module;

   public TracerRenderer(TracersModule module) {
      this.module = module;
   }

   public abstract void render(PoseStack poseStack, float tickDelta);

}
