package dev.oxygen.launcher;

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.net.URI;
import javax.swing.JLabel;
import javax.swing.JOptionPane;

public final class StandaloneLauncher {
   private static final URI REPOSITORY = URI.create("https://github.com/Comical123a/Oxygen");

   private StandaloneLauncher() {
   }

   public static void main(String[] args) {
      if (GraphicsEnvironment.isHeadless()) {
         System.err.println("Oxygen is a Minecraft mod, not a launcher or installer. Install Fabric Loader for Minecraft, then place this file in your mods folder.");
         return;
      }

      String message = "<html><div style='width: 400px'>"
         + "You tried to launch Oxygen (Minecraft mod) directly, but it's not a launcher or an installer.<br><br>"
         + "Instead, you must install Fabric Loader for Minecraft, and then place this file in your mods folder."
         + "</div></html>";
      Object[] options = {"Repository", "Close"};
      int selection = JOptionPane.showOptionDialog(
         null,
         new JLabel(message),
         "Oxygen Client",
         JOptionPane.DEFAULT_OPTION,
         JOptionPane.ERROR_MESSAGE,
         null,
         options,
         options[1]
      );

      if (selection == 0) {
         openRepository();
      }
   }

   private static void openRepository() {
      if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
         showBrowserError("Opening a web browser is not supported on this system.");
         return;
      }

      try {
         Desktop.getDesktop().browse(REPOSITORY);
      } catch (IOException | UnsupportedOperationException exception) {
         showBrowserError("Could not open the Oxygen repository: " + exception.getMessage());
      }
   }

   private static void showBrowserError(String message) {
      JOptionPane.showMessageDialog(null, message, "Oxygen Client", JOptionPane.ERROR_MESSAGE);
   }
}
