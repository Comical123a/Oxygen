package dev.oxygen.client.render;

/**
 * Tells the blur renderer what a blur call samples, which decides whether
 * FastBlur may serve it from a cached snapshot.
 */
public enum BlurSource {
   /**
    * The scene behind the GUI. It changes slowly relative to the frame rate,
    * so FastBlur may blur it once and reuse the result for a short while.
    */
   SCENE,
   /**
    * Content drawn earlier in the same frame (panels, tooltips). Always
    * blurred from the live framebuffer, never from a snapshot.
    */
   LIVE
}
