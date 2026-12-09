package dev.oxygen.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;

public interface LevelRendererFramebufferAccess {
   void oxygen$popFramebuffer();

   void oxygen$pushFramebuffer(RenderTarget target);
}
