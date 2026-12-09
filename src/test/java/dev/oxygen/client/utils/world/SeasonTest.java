package dev.oxygen.client.utils.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SeasonTest {
   @Test
   void monthsMapToTheNorthernHemisphereSeasons() {
      Season[] expected = {
         Season.WINTER, Season.WINTER, Season.SPRING, Season.SPRING, Season.SPRING, Season.SUMMER,
         Season.SUMMER, Season.SUMMER, Season.AUTUMN, Season.AUTUMN, Season.AUTUMN, Season.WINTER
      };
      for (int month = 1; month <= 12; month++) {
         assertEquals(expected[month - 1], Season.fromMonth(month), "month " + month);
      }
   }

   @Test
   void everyMonthBelongsToExactlyOneSeason() {
      for (int month = 1; month <= 12; month++) {
         int owners = 0;
         for (Season season : Season.values()) {
            if (season.containsMonth(month)) {
               owners++;
            }
         }
         assertEquals(1, owners, "month " + month);
      }
   }

   @Test
   void decemberBelongsToWinterEvenThoughItIsOutOfOrder() {
      assertTrue(Season.WINTER.containsMonth(12));
      assertFalse(Season.AUTUMN.containsMonth(12));
   }

   @Test
   void outOfRangeMonthsAreRejected() {
      for (int month : new int[] {-1, 0, 13, 100}) {
         assertThrows(IllegalArgumentException.class, () -> Season.fromMonth(month), "month " + month);
         for (Season season : Season.values()) {
            assertFalse(season.containsMonth(month));
         }
      }
   }
}
