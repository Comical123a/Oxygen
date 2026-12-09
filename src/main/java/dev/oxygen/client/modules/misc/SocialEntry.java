package dev.oxygen.client.modules.misc;

import dev.oxygen.client.settings.NamedEntry;
import dev.oxygen.client.settings.options.SocialRole;

public record SocialEntry(
   String name,
   SocialRole role
) implements NamedEntry {

   @Override
   public String getName() {
      return this.name;
   }
}
