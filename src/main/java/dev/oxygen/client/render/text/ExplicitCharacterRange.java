package dev.oxygen.client.render.text;

import dev.oxygen.client.utils.inventory.CharacterConsumer;

public class ExplicitCharacterRange implements CharacterRange {
   private final char[] characters;
   public ExplicitCharacterRange(char... characters) {
      this.characters = characters;
   }

   @Override
   public void forEachCharacter(CharacterConsumer consumer) {
      for (char character : this.characters) {
         consumer.accept(character);
      }
   }
}
