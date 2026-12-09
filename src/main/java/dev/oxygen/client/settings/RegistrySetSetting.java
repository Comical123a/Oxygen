package dev.oxygen.client.settings;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

public final class RegistrySetSetting<E> extends SetSetting<E> {
   private final Registry<E> registry;
   private Registry<E> fallbackRegistry;

   @SafeVarargs
   public RegistrySetSetting(String name, Registry<E> entryRegistry, E... defaultEntries) {
      super(name, defaultEntries);
      this.registry = entryRegistry;
   }

   @SafeVarargs
   public RegistrySetSetting(String name, Registry<E> entryRegistry, Predicate<? super Set<E>> visibility, E... defaultEntries) {
      super(name, visibility, defaultEntries);
      this.registry = entryRegistry;
   }

   @Override
   public E parseEntry(String text) {
      Identifier identifier = Identifier.parse(text);
      return this.lookup(identifier).orElse(null);
   }

   /**
    * The main registry may not have been populated yet (for example the filtered food registry is
    * only filled once the client has joined a world, because 26.3 binds item components that late).
    * Resolve through the fallback so saved ids survive early config load.
    */
   private Optional<E> lookup(Identifier identifier) {
      Optional<E> entry = this.registry.get(identifier).map(Reference::value);
      if (entry.isEmpty() && this.fallbackRegistry != null) {
         entry = this.fallbackRegistry.get(identifier).map(Reference::value);
      }
      return entry;
   }

   public RegistrySetSetting<E> withFallbackRegistry(Registry<E> fallback) {
      this.fallbackRegistry = fallback;
      return this;
   }

   @Override
   public Collection<E> getAvailableEntries() {
      return this.registry.stream().toList();
   }

   @Override
   public void fromJson(JsonElement json) {
      if (json.isJsonArray()) {
         this.getValue().clear();
         JsonArray array = json.getAsJsonArray();
         for (JsonElement element : array) {
            String identifierText = element.getAsString();
            Identifier identifier = Identifier.parse(identifierText);
            this.lookup(identifier).ifPresent(this.getValue()::add);
         }
      }
   }

   public void modifyEntries(Consumer<Set<E>> editor) {
      editor.accept(this.getValue());
      this.runChangeCallback();
   }

   @Override
   public String formatEntry(E entry) {
      Identifier identifier = this.registry.getKey(entry);
      if (identifier == null && this.fallbackRegistry != null) {
         identifier = this.fallbackRegistry.getKey(entry);
      }
      if (identifier == null) {
         return null;
      }

      return identifier.toShortLanguageKey();
   }

   public Registry<E> getRegistry() {
      return this.registry;
   }
}
