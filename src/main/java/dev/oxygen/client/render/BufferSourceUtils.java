package dev.oxygen.client.render;

import dev.oxygen.client.render.OxygenBufferSource;

public final class BufferSourceUtils {
   private BufferSourceUtils() {
   }

   public static void cleanup(OxygenBufferSource source) {
      if (source instanceof BufferSourceCleanup cleanup) {
         cleanup.oxygen$cleanAll();
      }
   }
}
