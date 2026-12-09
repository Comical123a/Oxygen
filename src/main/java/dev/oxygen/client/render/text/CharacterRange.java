package dev.oxygen.client.render.text;

import dev.oxygen.client.utils.inventory.CharacterConsumer;

import java.util.Collection;

public interface CharacterRange {
   default void addTo(Collection characters) {
      this.forEachCharacter(characters::add);
   }

   void forEachCharacter(CharacterConsumer consumer);
}
