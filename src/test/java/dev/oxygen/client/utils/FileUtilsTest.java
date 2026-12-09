package dev.oxygen.client.utils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileUtilsTest {
   @TempDir
   Path directory;

   @Test
   void utf8RoundTripsUnicodeAndNewlines() throws IOException {
      Path file = this.directory.resolve("text.txt");
      String text = "Hello, 世界\nsecond line";
      FileUtils.writeUtf8(file, text);
      assertEquals(text, FileUtils.readUtf8(file));
      assertArrayEquals(text.getBytes(StandardCharsets.UTF_8), FileUtils.readBytes(file));
   }

   @Test
   void byteRoundTripPreservesEveryValue() throws IOException {
      byte[] bytes = new byte[256];
      for (int index = 0; index < bytes.length; index++) {
         bytes[index] = (byte)index;
      }
      Path file = this.directory.resolve("bytes.bin");
      FileUtils.writeBytes(file, bytes);
      assertArrayEquals(bytes, FileUtils.readBytes(file));
   }

   @Test
   void existingPathWinsOverSuffixedCandidates() throws IOException {
      Path base = this.directory.resolve("config.json");
      Files.writeString(base, "base");
      Files.writeString(this.directory.resolve("config.json.bak"), "backup");
      assertEquals(base, FileUtils.findExistingWithSuffixes(base, ".bak"));
   }

   @Test
   void findsTheFirstExistingSuffixInOrder() throws IOException {
      Path base = this.directory.resolve("config.json");
      Files.writeString(this.directory.resolve("config.json.bak"), "backup");
      Files.writeString(this.directory.resolve("config.json.old"), "old");
      assertEquals(
         this.directory.resolve("config.json.bak"),
         FileUtils.findExistingWithSuffixes(base, ".bak", ".old")
      );
   }

   @Test
   void fallsBackToTheOriginalPathWhenNoCandidateExists() {
      Path base = this.directory.resolve("missing.json");
      assertEquals(base, FileUtils.findExistingWithSuffixes(base, ".bak", ".old"));
      assertEquals(base, FileUtils.findExistingWithSuffixes(base));
   }

   @Test
   void missingFileIsReportedAsIOException() {
      assertThrows(IOException.class, () -> FileUtils.readBytes(this.directory.resolve("missing.bin")));
   }
}
