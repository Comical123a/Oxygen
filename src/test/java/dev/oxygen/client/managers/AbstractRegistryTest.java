package dev.oxygen.client.managers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

@SuppressWarnings({"rawtypes", "unchecked"})
class AbstractRegistryTest {
   private static final class StringRegistry extends AbstractRegistry<String> {
      StringRegistry(Collection<String> entries) {
         super(entries);
      }

      @Override
      public boolean register(Object entry) {
         return this.entries.add((String)entry);
      }

      @Override
      public boolean unregister(Object entry) {
         return this.entries.remove(entry);
      }
   }

   private static StringRegistry registryOf(String... names) {
      return new StringRegistry(new ArrayList<>(List.of(names)));
   }

   @Test
   void getRegistryExposesTheBackingCollection() {
      Collection<String> backing = new ArrayList<>(List.of("a", "b"));
      assertSame(backing, new StringRegistry(backing).getRegistry());
   }

   @Test
   void theRegistryViewReflectsLaterChanges() {
      StringRegistry registry = registryOf("a");
      Collection view = registry.getRegistry();
      registry.register("b");
      assertEquals(List.of("a", "b"), List.copyOf(view));
      registry.unregister("a");
      assertEquals(List.of("b"), List.copyOf(view));
   }

   @Test
   void findFirstReturnsTheFirstMatchInIterationOrder() {
      StringRegistry registry = registryOf("apple", "avocado", "banana");
      Predicate startsWithA = name -> ((String)name).startsWith("a");
      assertEquals(Optional.of("apple"), registry.findFirst(startsWithA));
   }

   @Test
   void findFirstIsEmptyWhenNothingMatches() {
      StringRegistry registry = registryOf("apple", "banana");
      assertEquals(Optional.empty(), registry.findFirst(name -> ((String)name).startsWith("z")));
   }

   @Test
   void findFirstOnAnEmptyRegistryIsEmpty() {
      assertEquals(Optional.empty(), registryOf().findFirst(name -> true));
   }

   @Test
   void findFirstOrNullReturnsTheFirstMatch() {
      StringRegistry registry = registryOf("apple", "avocado", "banana");
      assertEquals("apple", registry.findFirstOrNull(name -> ((String)name).startsWith("a")));
      assertEquals("banana", registry.findFirstOrNull(name -> ((String)name).startsWith("b")));
   }

   @Test
   void findFirstOrNullReturnsNullWhenNothingMatches() {
      assertNull(registryOf("apple").findFirstOrNull(name -> false));
      assertNull(registryOf().findFirstOrNull(name -> true));
   }

   @Test
   void searchingStopsAtTheFirstMatch() {
      StringRegistry registry = registryOf("a", "b", "c", "d");
      AtomicInteger tested = new AtomicInteger();
      registry.findFirst(name -> {
         tested.incrementAndGet();
         return name.equals("b");
      });
      assertEquals(2, tested.get());
      tested.set(0);
      registry.findFirstOrNull(name -> {
         tested.incrementAndGet();
         return name.equals("c");
      });
      assertEquals(3, tested.get());
   }

   @Test
   void everyEntryIsTestedWhenNothingMatches() {
      StringRegistry registry = registryOf("a", "b", "c");
      AtomicInteger tested = new AtomicInteger();
      registry.findFirst(name -> {
         tested.incrementAndGet();
         return false;
      });
      assertEquals(3, tested.get());
   }

   @Test
   void lookupsFollowTheOrderOfAnOrderedCollection() {
      StringRegistry registry = new StringRegistry(new LinkedHashSet<>(List.of("z", "m", "a")));
      assertEquals(Optional.of("z"), registry.findFirst(name -> true));
   }

   @Test
   void lookupsSeeEntriesRegisteredAfterConstruction() {
      StringRegistry registry = registryOf();
      assertFalse(registry.findFirst(name -> name.equals("late")).isPresent());
      assertTrue(registry.register("late"));
      assertTrue(registry.findFirst(name -> name.equals("late")).isPresent());
   }
}
