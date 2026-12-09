package dev.oxygen.client.gui;

/**
 * Cursor shapes used by Oxygen screens.
 *
 * <p>26.3 replaced the GLFW cursor API with SDL-backed {@link com.mojang.blaze3d.platform.cursor.CursorType}.
 * The vanilla type only exposes {@code DEFAULT} publicly, so every Oxygen shape currently resolves to it.
 * TODO: map POINTER/INPUT onto SDL system cursors once vanilla exposes them.
 */
public enum CursorType {
   STANDARD(com.mojang.blaze3d.platform.cursor.CursorType.DEFAULT),
   POINTER(com.mojang.blaze3d.platform.cursor.CursorType.DEFAULT),
   INPUT(com.mojang.blaze3d.platform.cursor.CursorType.DEFAULT);

   private static CursorType currentCursor = STANDARD;
   private final com.mojang.blaze3d.platform.cursor.CursorType handle;

   CursorType(com.mojang.blaze3d.platform.cursor.CursorType handle) {
      this.handle = handle;
   }

   public com.mojang.blaze3d.platform.cursor.CursorType getHandle() {
      return this.handle;
   }

   public void apply() {
      if (this != currentCursor) {
         this.handle.select();
         currentCursor = this;
      }
   }
}
