package dev.oxygen.client.utils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Random;
import java.util.zip.Deflater;
import org.junit.jupiter.api.Test;

class CompressionUtilsTest {
   private static byte[] randomBytes(int length, long seed) {
      byte[] bytes = new byte[length];
      new Random(seed).nextBytes(bytes);
      return bytes;
   }

   @Test
   void roundTripsInputsAroundTheInternalBufferSize() {
      for (int length : new int[] {0, 1, 2, 100, 8191, 8192, 8193, 16384, 100_000}) {
         byte[] original = randomBytes(length, length);
         byte[] restored = CompressionUtils.inflate(CompressionUtils.deflate(original, Deflater.DEFAULT_COMPRESSION));
         assertArrayEquals(original, restored, "length " + length);
      }
   }

   @Test
   void roundTripsAtEveryCompressionLevel() {
      byte[] original = "the quick brown fox jumps over the lazy dog ".repeat(500).getBytes();
      for (int level = Deflater.NO_COMPRESSION; level <= Deflater.BEST_COMPRESSION; level++) {
         assertArrayEquals(original, CompressionUtils.inflate(CompressionUtils.deflate(original, level)), "level " + level);
      }
   }

   @Test
   void repetitiveDataActuallyShrinks() {
      byte[] zeros = new byte[100_000];
      byte[] compressed = CompressionUtils.deflate(zeros, Deflater.BEST_COMPRESSION);
      assertTrue(compressed.length < 1_000, "compressed to " + compressed.length);
      assertEquals(zeros.length, CompressionUtils.inflate(compressed).length);
   }

   @Test
   void higherLevelsAreNotLargerOnCompressibleData() {
      byte[] text = "abcabcabcabd".repeat(2_000).getBytes();
      int none = CompressionUtils.deflate(text, Deflater.NO_COMPRESSION).length;
      int best = CompressionUtils.deflate(text, Deflater.BEST_COMPRESSION).length;
      assertTrue(best < none);
   }

   @Test
   void garbageInputIsReportedAsIllegalArgument() {
      assertThrows(IllegalArgumentException.class, () -> CompressionUtils.inflate(new byte[] {0, 1, 2, 3, 4, 5}));
   }

   @Test
   void emptyInputInflatesToNothing() {
      assertEquals(0, CompressionUtils.inflate(new byte[0]).length);
   }

   @Test
   void characterization_truncatedStreamsReturnThePrefixWithoutFailing() {
      byte[] original = randomBytes(50_000, 7);
      byte[] compressed = CompressionUtils.deflate(original, Deflater.DEFAULT_COMPRESSION);
      byte[] truncated = Arrays.copyOf(compressed, compressed.length / 2);
      byte[] partial = CompressionUtils.inflate(truncated);
      assertTrue(partial.length < original.length);
      assertArrayEquals(Arrays.copyOf(original, partial.length), partial, "what was recovered is a correct prefix");
   }
}
