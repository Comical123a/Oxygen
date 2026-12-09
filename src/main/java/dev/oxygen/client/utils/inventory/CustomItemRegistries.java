package dev.oxygen.client.utils.inventory;

import com.mojang.serialization.Lifecycle;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.DefaultedMappedRegistry;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public final class CustomItemRegistries {

   private static final List<RegistryInstaller> registryInstallers = new ArrayList<>();
   private static boolean initialized;
   public static final DefaultedRegistry foodItems = createFilteredItemRegistry(
      "food", (Predicate<Item>)ItemUtils::isFood
   );
   public static final DefaultedRegistry smithingTemplates = createFilteredItemRegistry(
      "templates", (Predicate<Item>)ItemUtils::isSmithingTemplate
   );
   public static final DefaultedRegistry trimMaterials = createFilteredItemRegistry(
      "trim_materials", (Predicate<Item>)ItemUtils::providesTrimMaterial
   );

   private CustomItemRegistries() {
   }

   /**
    * Fills the filtered item registries. In 26.3 item components only become available once the
    * client has collected registry data while joining a world, so this must not run during the
    * client entrypoint. It is invoked on {@code ClientPlayConnectionEvents.JOIN}.
    */
   public static void initialize() {
      if (initialized) {
         return;
      }
      initialized = true;
      registryInstallers.forEach(RegistryInstaller::installContents);
   }

   private static DefaultedRegistry createDeferredRegistry(
      String path, String defaultEntry, Consumer installer
   ) {
      Identifier registryId = Identifier.fromNamespaceAndPath("oxygen", path);
      ResourceKey registryKey = ResourceKey.createRegistryKey(registryId);
      DefaultedMappedRegistry registry = new DefaultedMappedRegistry(defaultEntry, registryKey, Lifecycle.stable(), false);
      registryInstallers.add(new RegistryInstaller(registry, installer));
      return registry;
   }

   private static DefaultedRegistry createFilteredItemRegistry(String path, Predicate itemFilter) {
      return createDeferredRegistry(
         path,
         "air",
         (Consumer<WritableRegistry>)targetRegistry -> BuiltInRegistries.ITEM.listElements()
            .filter((Predicate<Reference>)candidateHolder -> itemFilter.test((Item)candidateHolder.value()))
            .forEach((Consumer<Reference>)matchingHolder -> {
               ResourceKey itemKey = matchingHolder.key();
               targetRegistry.register(itemKey, (Item)matchingHolder.value(), RegistrationInfo.BUILT_IN);
            })
      );
   }

   record RegistryInstaller(
      WritableRegistry registry,
      Consumer installer
   ) {

      public Consumer getInstaller() {
         return this.installer;
      }

      public void installContents() {
         this.installer.accept(this.registry);
      }

      public WritableRegistry getRegistry() {
         return this.registry;
      }

   }
}
