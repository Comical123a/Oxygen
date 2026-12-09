package dev.oxygen.client.audio;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OfflineSoundAssetsTest {
   private static final String PREFIX = "/assets/oxygen/offline/killstreaks/";

   @TempDir
   Path root;

   private static List<String> manifest() throws IOException {
      try (InputStream input = OfflineSoundAssets.class.getResourceAsStream(PREFIX + "manifest.txt")) {
         assertNotNull(input, "the sound pack manifest must be on the classpath");
         return new String(input.readAllBytes(), StandardCharsets.UTF_8).lines().filter(line -> !line.isBlank()).toList();
      }
   }

   private static byte[] resource(String relativePath) throws IOException {
      try (InputStream input = OfflineSoundAssets.class.getResourceAsStream(PREFIX + relativePath)) {
         assertNotNull(input, "missing resource " + relativePath);
         return input.readAllBytes();
      }
   }

   private static long countFiles(Path directory) throws IOException {
      try (Stream<Path> files = Files.walk(directory)) {
         return files.filter(Files::isRegularFile).count();
      }
   }

   // --- The bundled sound pack ----------------------------------------------------------------

   @Test
   void theManifestListsAtLeastOneSound() throws IOException {
      assertFalse(manifest().isEmpty());
   }

   @Test
   void everyManifestEntryIsAnOggFileWithASafeRelativePath() throws IOException {
      for (String entry : manifest()) {
         assertTrue(entry.endsWith(".ogg"), entry);
         assertFalse(entry.startsWith("/") || entry.startsWith("\\"), "absolute path: " + entry);
         assertFalse(entry.contains(".."), "path traversal: " + entry);
         assertFalse(entry.contains("\\"), "backslash in path: " + entry);
      }
   }

   @Test
   void theManifestHasNoDuplicates() throws IOException {
      List<String> entries = manifest();
      assertEquals(entries.size(), new HashSet<>(entries).size());
   }

   @Test
   void everyManifestEntryHasABundledResource() throws IOException {
      for (String entry : manifest()) {
         assertTrue(resource(entry).length > 0, entry + " is empty");
      }
   }

   @Test
   void everyBundledSoundIsARealOggStream() throws IOException {
      for (String entry : manifest()) {
         byte[] header = resource(entry);
         assertEquals("OggS", new String(header, 0, 4, StandardCharsets.US_ASCII), entry);
      }
   }

   // --- Installing ----------------------------------------------------------------------------

   @Test
   void installingIntoAMissingDirectoryCopiesEverySound() throws IOException {
      Path target = this.root.resolve("killstreaks");
      OfflineSoundAssets.installKillstreaks(target);
      for (String entry : manifest()) {
         assertTrue(Files.isRegularFile(target.resolve(entry)), entry);
      }
      assertEquals(manifest().size(), countFiles(target));
   }

   @Test
   void installedFilesMatchTheBundledResourcesByteForByte() throws IOException {
      Path target = this.root.resolve("killstreaks");
      OfflineSoundAssets.installKillstreaks(target);
      for (String entry : manifest()) {
         assertArrayEquals(resource(entry), Files.readAllBytes(target.resolve(entry)), entry);
      }
   }

   @Test
   void theSoundsKeepTheirSubfolderLayout() throws IOException {
      Path target = this.root.resolve("killstreaks");
      OfflineSoundAssets.installKillstreaks(target);
      Set<String> folders = new HashSet<>();
      for (String entry : manifest()) {
         folders.add(target.resolve(entry).getParent().getFileName().toString());
      }
      assertTrue(folders.size() > 1, "sounds are grouped into per-streak folders");
   }

   @Test
   void missingParentDirectoriesAreCreated() throws IOException {
      Path target = this.root.resolve("a").resolve("b").resolve("killstreaks");
      OfflineSoundAssets.installKillstreaks(target);
      assertEquals(manifest().size(), countFiles(target));
   }

   @Test
   void anExistingDirectoryIsLeftAlone() throws IOException {
      Path target = Files.createDirectory(this.root.resolve("killstreaks"));
      OfflineSoundAssets.installKillstreaks(target);
      assertEquals(0, countFiles(target), "an existing directory means the user manages the pack");
   }

   @Test
   void anExistingDirectoryWithUserFilesIsNotModified() throws IOException {
      Path target = Files.createDirectory(this.root.resolve("killstreaks"));
      Files.writeString(target.resolve("custom.ogg"), "mine");
      OfflineSoundAssets.installKillstreaks(target);
      assertEquals(1, countFiles(target));
      assertEquals("mine", Files.readString(target.resolve("custom.ogg")));
   }

   @Test
   void aFileInTheWayIsReportedWithoutThrowingAndLeftUntouched() throws IOException {
      Path target = Files.writeString(this.root.resolve("killstreaks"), "I am a file");
      assertDoesNotThrow(() -> OfflineSoundAssets.installKillstreaks(target));
      assertTrue(Files.isRegularFile(target));
      assertEquals("I am a file", Files.readString(target));
   }

   @Test
   void theTargetPathIsNormalizedBeforeInstalling() throws IOException {
      Path withDots = this.root.resolve("elsewhere").resolve("..").resolve("normalized");
      OfflineSoundAssets.installKillstreaks(withDots);
      assertEquals(manifest().size(), countFiles(this.root.resolve("normalized")));
      assertFalse(Files.exists(this.root.resolve("elsewhere")));
   }

   @Test
   void installingTwiceKeepsTheFirstInstallation() throws IOException {
      Path target = this.root.resolve("killstreaks");
      OfflineSoundAssets.installKillstreaks(target);
      String first = manifest().get(0);
      Files.writeString(target.resolve(first), "edited by the user");
      OfflineSoundAssets.installKillstreaks(target);
      assertEquals("edited by the user", Files.readString(target.resolve(first)));
   }
}
