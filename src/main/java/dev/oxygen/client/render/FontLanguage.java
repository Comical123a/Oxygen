package dev.oxygen.client.render;

import dev.oxygen.client.render.text.CharacterRange;
import dev.oxygen.client.render.text.ContiguousCharacterRange;
import dev.oxygen.client.render.text.DeltaEncodedCharacterRange;
import dev.oxygen.client.render.text.ExplicitCharacterRange;
import dev.oxygen.client.OxygenClient;

public enum FontLanguage {
   SPECIAL(new ExplicitCharacterRange('∞', '♫', '♪', '⋆', 'ᴍ', 'ɪ', 'ᴏ')),
   LATIN(new ContiguousCharacterRange(0, 383)),
   CYRILLIC(new ContiguousCharacterRange(1024, 1327)),
   CHINESE(new DeltaEncodedCharacterRange(19968, OxygenClient.class.getResourceAsStream("/assets/oxygen/font/range_cn.bin"))),
   JAPANESE(
      new DeltaEncodedCharacterRange(19968, OxygenClient.class.getResourceAsStream("/assets/oxygen/font/range_jp.bin"))
   ),
   JAPANESE_ALPHABET(new ContiguousCharacterRange(12288, 12543));

   private final CharacterRange characterRange;

   FontLanguage(CharacterRange characterRange) {
      this.characterRange = characterRange;
   }

   public CharacterRange getRange() {
      return this.characterRange;
   }

}
