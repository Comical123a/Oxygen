package dev.oxygen.client.render.text;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CharacterRangeTest {
   private static Character[] characters(CharacterRange range) {
      List<Character> characters = new ArrayList<>();
      range.addTo(characters);
      return characters.toArray(Character[]::new);
   }

   private static InputStream shorts(short... values) {
      ByteBuffer buffer = ByteBuffer.allocate(values.length * Short.BYTES);
      for (short value : values) {
         buffer.putShort(value);
      }
      return new ByteArrayInputStream(buffer.array());
   }

   @Test
   void explicitRangesPreserveOrderAndDuplicates() {
      assertArrayEquals(new Character[] {'a', 'b', 'c'}, characters(new ExplicitCharacterRange('a', 'b', 'c')));
      assertArrayEquals(new Character[] {'a', 'a'}, characters(new ExplicitCharacterRange('a', 'a')));
      assertArrayEquals(new Character[0], characters(new ExplicitCharacterRange()));
   }

   @Test
   void contiguousRangesIncludeBothEnds() {
      assertArrayEquals(new Character[] {'A', 'B', 'C'}, characters(new ContiguousCharacterRange('A', 'C')));
      assertArrayEquals(new Character[] {'A'}, characters(new ContiguousCharacterRange('A', 'A')));
      assertArrayEquals(new Character[0], characters(new ContiguousCharacterRange('C', 'A')));
   }

   @Test
   void deltaRangesAccumulateEachDelta() {
      CharacterRange range = new DeltaEncodedCharacterRange('A', shorts((short)1, (short)2, (short)-1));
      assertArrayEquals(new Character[] {'B', 'D', 'C'}, characters(range));
   }

   @Test
   void deltaRangesCanBeEmptyOrHaveOneEntry() {
      assertArrayEquals(new Character[0], characters(new DeltaEncodedCharacterRange('A', shorts())));
      assertArrayEquals(new Character[] {'A'}, characters(new DeltaEncodedCharacterRange('A', shorts((short)0))));
   }

   @Test
   void deltaRangeReadsBigEndianShorts() {
      CharacterRange range = new DeltaEncodedCharacterRange('A', shorts((short)0x0102));
      assertArrayEquals(new Character[] {(char)('A' + 0x0102)}, characters(range));
   }

   @Test
   void failedInputStreamIsReportedAsRuntimeException() {
      InputStream failing = new InputStream() {
         @Override
         public int read() throws IOException {
            throw new IOException("boom");
         }
      };
      assertThrows(RuntimeException.class, () -> new DeltaEncodedCharacterRange('A', failing));
   }
}
