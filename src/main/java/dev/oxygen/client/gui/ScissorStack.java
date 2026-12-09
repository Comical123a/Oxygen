package dev.oxygen.client.gui;

import dev.oxygen.client.render.GuiScaleUtils;
import dev.oxygen.client.ClientAccess;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.ScissorState;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import org.joml.Vector4d;
import org.joml.Vector4i;

public final class ScissorStack implements ClientAccess {
   private static final Deque<ScissorRegion> regions = new ArrayDeque<>();

   private ScissorStack() {
   }

   public static void pop() {
      // Be defensive: an unmatched pop should not crash the render thread.
      if (regions.isEmpty()) {
         return;
      }

      regions.removeLast();
      restorePreviousScissor();
   }

   public static void push(int x, int y, int width, int height) {
      ScissorRegion region = ScissorRegion.create(x, y, width, height);
      regions.addLast(region);

      Vector4i bounds = region.framebufferBounds();
      boolean enabled = tryEnableFramebufferScissor(bounds.x, bounds.y, bounds.z, bounds.w);
      if (!enabled && regions.size() == 1) {
         // An empty root region is wholly outside the framebuffer. Disable any
         // stale scissor state; the geometry itself is outside the render area.
         getScissorState().disable();
      }
      // For an empty nested region, retain the previous scissor. The nested
      // geometry is disjoint from the parent clip, so the parent clip rejects it.
   }

   private static ScissorState getScissorState() {
      return RenderSystem.getScissorStateForRenderTypeDraws();
   }

   public static void pushIntersection(int x, int y, int width, int height) {
      ScissorRegion previousRegion = regions.peekLast();
      if (previousRegion == null) {
         push(x, y, width, height);
         return;
      }

      Vector4i previousBounds = previousRegion.guiBounds();
      long intersectionLeft = Math.max((long)previousBounds.x, (long)x);
      long intersectionTop = Math.max((long)previousBounds.y, (long)y);
      long intersectionRight = Math.min(
         (long)previousBounds.x + previousBounds.z,
         (long)x + width
      );
      long intersectionBottom = Math.min(
         (long)previousBounds.y + previousBounds.w,
         (long)y + height
      );

      int intersectionWidth = toNonNegativeInt(intersectionRight - intersectionLeft);
      int intersectionHeight = toNonNegativeInt(intersectionBottom - intersectionTop);
      push((int)intersectionLeft, (int)intersectionTop, intersectionWidth, intersectionHeight);
   }

   private static int toNonNegativeInt(long value) {
      return (int)Math.min(Math.max(value, 0L), Integer.MAX_VALUE);
   }

   /**
    * Enables a framebuffer scissor after clipping it to the active window.
    * Empty rectangles are ignored rather than passed to Minecraft, whose
    * render pass rejects scissors with a zero width or height.
    */
   public static void enableFramebufferScissor(int x, int y, int width, int height) {
      if (!tryEnableFramebufferScissor(x, y, width, height)) {
         getScissorState().disable();
      }
   }

   private static boolean tryEnableFramebufferScissor(int x, int y, int width, int height) {
      int framebufferWidth = Math.max(oxygenMinecraft.getWindow().getWidth(), 0);
      int framebufferHeight = Math.max(oxygenMinecraft.getWindow().getHeight(), 0);

      long clippedLeft = Math.min(Math.max((long)x, 0L), framebufferWidth);
      long clippedTop = Math.min(Math.max((long)y, 0L), framebufferHeight);
      long clippedRight = Math.min(
         (long)x + Math.max((long)width, 0L),
         framebufferWidth
      );
      long clippedBottom = Math.min(
         (long)y + Math.max((long)height, 0L),
         framebufferHeight
      );

      // FrontendRenderPass.enableScissor requires BOTH dimensions to be > 0.
      // This also handles rectangles wholly beyond any framebuffer edge.
      if (clippedRight <= clippedLeft || clippedBottom <= clippedTop) {
         return false;
      }

      getScissorState().enable(
         (int)clippedLeft,
         (int)clippedTop,
         (int)(clippedRight - clippedLeft),
         (int)(clippedBottom - clippedTop)
      );
      return true;
   }

   private static void restorePreviousScissor() {
      getScissorState().disable();

      // Empty regions do not replace the scissor that was active before them.
      // Walk backwards until the last region that can produce a valid scissor.
      Iterator<ScissorRegion> iterator = regions.descendingIterator();
      while (iterator.hasNext()) {
         Vector4i bounds = iterator.next().framebufferBounds();
         if (tryEnableFramebufferScissor(bounds.x, bounds.y, bounds.z, bounds.w)) {
            return;
         }
      }
   }

   record ScissorRegion(
      Vector4i guiBounds,
      Vector4i framebufferBounds
   ) {
      private static final Vector4d framebufferBoundsScratch = new Vector4d();

      public static ScissorRegion create(int x, int y, int width, int height) {
         double framebufferScale = ClientAccess.oxygenMinecraft.getWindow().getGuiScale()
            * GuiScaleUtils.getScaleMultiplier();
         float guiHeight = (float)(
            ClientAccess.oxygenMinecraft.getWindow().getHeight() / framebufferScale
         );

         framebufferBoundsScratch.set(x, guiHeight - y - height, width, height)
            .mul(framebufferScale)
            .sub(0.0, 0.0, 0.0, 1.0);

         Vector4i guiBounds = new Vector4i(x, y, width, height);
         Vector4i framebufferBounds = new Vector4i(framebufferBoundsScratch, 0);
         return new ScissorRegion(guiBounds, framebufferBounds);
      }
   }
}
