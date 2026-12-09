package dev.oxygen.client.utils.collections;

import net.minecraft.resources.Identifier;
import java.util.Objects;

public final class NamedIdentifier {
   public static final NamedIdentifier NONE = new NamedIdentifier("none");
   private final Identifier identifier;
   private final String name;
   private final String category;

   public NamedIdentifier(String category, String name) {
      this.identifier = Identifier.fromNamespaceAndPath(
         namespaceForCategory(category),
         "sounds/" + category + "/" + name + ".ogg"
      );
      this.name = name;
      this.category = category;
   }

   public NamedIdentifier(String name) {
      this("system", name);
   }

   private static String namespaceForCategory(String category) {
      return category.equalsIgnoreCase("system") ? "oxygen" : "oxygen-mount";
   }

   public String getCategory() {
      return this.category;
   }

   public String getName() {
      return this.name;
   }

   public Identifier toIdentifier() {
      return this.identifier;
   }

   @Override
   public boolean equals(Object other) {
      return other instanceof NamedIdentifier namedIdentifier
         && this.identifier.equals(namedIdentifier.identifier);
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.identifier);
   }

   @Override
   public String toString() {
      return this.identifier.toString();
   }
}
