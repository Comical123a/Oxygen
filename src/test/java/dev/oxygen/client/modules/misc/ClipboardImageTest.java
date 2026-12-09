package dev.oxygen.client.modules.misc;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

class ClipboardImageTest {
   private final BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_ARGB);

   @Test
   void onlyTheImageFlavorIsOffered() {
      assertArrayEquals(new DataFlavor[] {DataFlavor.imageFlavor}, new ClipboardImage(this.image).getTransferDataFlavors());
   }

   @Test
   void theImageFlavorIsSupported() {
      assertTrue(new ClipboardImage(this.image).isDataFlavorSupported(DataFlavor.imageFlavor));
   }

   @Test
   void otherFlavorsAreNotSupported() {
      ClipboardImage clipboardImage = new ClipboardImage(this.image);
      assertFalse(clipboardImage.isDataFlavorSupported(DataFlavor.stringFlavor));
      assertFalse(clipboardImage.isDataFlavorSupported(DataFlavor.javaFileListFlavor));
      assertFalse(clipboardImage.isDataFlavorSupported(null));
   }

   @Test
   void theImageIsReturnedForTheImageFlavor() throws Exception {
      assertSame(this.image, new ClipboardImage(this.image).getTransferData(DataFlavor.imageFlavor));
   }

   @Test
   void requestingAnotherFlavorFails() {
      ClipboardImage clipboardImage = new ClipboardImage(this.image);
      assertThrows(UnsupportedFlavorException.class, () -> clipboardImage.getTransferData(DataFlavor.stringFlavor));
      assertThrows(UnsupportedFlavorException.class, () -> clipboardImage.getTransferData(null));
   }

   @Test
   void aNullImageIsHandedBackAsIs() throws Exception {
      assertNull(new ClipboardImage(null).getTransferData(DataFlavor.imageFlavor));
   }
}
