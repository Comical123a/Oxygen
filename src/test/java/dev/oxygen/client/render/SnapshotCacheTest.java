package dev.oxygen.client.render;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SnapshotCacheTest {
   private static final long REFRESH = 50_000_000L;
   private static final long NOW = 1_000_000_000L;
   private static final KawasePlanner.Plan PLAN = new KawasePlanner.Plan(2, 0.6875F, 1.0F);

   private SnapshotCache cache;

   @BeforeEach
   void setUp() {
      this.cache = new SnapshotCache();
   }

   @Test
   void emptyCacheIsNeverFresh() {
      assertFalse(this.cache.isFresh(PLAN, 1920, 1080, NOW, REFRESH));
   }

   @Test
   void freshUntilTheRefreshIntervalElapses() {
      this.cache.store(PLAN, 1920, 1080, NOW);
      assertTrue(this.cache.isFresh(PLAN, 1920, 1080, NOW, REFRESH));
      assertTrue(this.cache.isFresh(PLAN, 1920, 1080, NOW + REFRESH - 1, REFRESH));
      assertFalse(this.cache.isFresh(PLAN, 1920, 1080, NOW + REFRESH, REFRESH), "the interval is exclusive");
      assertFalse(this.cache.isFresh(PLAN, 1920, 1080, NOW + REFRESH * 10, REFRESH));
   }

   @Test
   void zeroRefreshNeverReusesASnapshot() {
      this.cache.store(PLAN, 1920, 1080, NOW);
      assertFalse(this.cache.isFresh(PLAN, 1920, 1080, NOW, 0L));
   }

   @Test
   void aDifferentChainInvalidatesTheSnapshot() {
      this.cache.store(PLAN, 1920, 1080, NOW);
      assertFalse(this.cache.isFresh(new KawasePlanner.Plan(3, 0.6875F, 1.0F), 1920, 1080, NOW, REFRESH));
      assertFalse(this.cache.isFresh(new KawasePlanner.Plan(2, 0.75F, 1.0F), 1920, 1080, NOW, REFRESH));
   }

   @Test
   void theMixAmountIsNotPartOfTheKey() {
      // Amount is applied when compositing, so a fade-in must not rebuild the snapshot.
      this.cache.store(PLAN, 1920, 1080, NOW);
      assertTrue(this.cache.isFresh(new KawasePlanner.Plan(2, 0.6875F, 0.3F), 1920, 1080, NOW, REFRESH));
   }

   @Test
   void aResizeInvalidatesTheSnapshot() {
      this.cache.store(PLAN, 1920, 1080, NOW);
      assertFalse(this.cache.isFresh(PLAN, 1280, 1080, NOW, REFRESH));
      assertFalse(this.cache.isFresh(PLAN, 1920, 720, NOW, REFRESH));
   }

   @Test
   void invalidateForcesARebuildAndStoringMakesItFreshAgain() {
      this.cache.store(PLAN, 1920, 1080, NOW);
      this.cache.invalidate();
      assertFalse(this.cache.isFresh(PLAN, 1920, 1080, NOW, REFRESH));
      this.cache.store(PLAN, 1920, 1080, NOW + 1);
      assertTrue(this.cache.isFresh(PLAN, 1920, 1080, NOW + 2, REFRESH));
   }

   @Test
   void storingReplacesThePreviousSnapshot() {
      this.cache.store(PLAN, 1920, 1080, NOW);
      KawasePlanner.Plan other = new KawasePlanner.Plan(3, 0.5F, 1.0F);
      this.cache.store(other, 1920, 1080, NOW);
      assertFalse(this.cache.isFresh(PLAN, 1920, 1080, NOW, REFRESH), "single slot: the old plan is gone");
      assertTrue(this.cache.isFresh(other, 1920, 1080, NOW, REFRESH));
   }

   @Test
   void survivesTheNanoTimeCounterWrappingAround() {
      long justBeforeWrap = Long.MAX_VALUE - 10;
      this.cache.store(PLAN, 1920, 1080, justBeforeWrap);
      long sixteenNanosLater = Long.MIN_VALUE + 5;
      assertTrue(this.cache.isFresh(PLAN, 1920, 1080, sixteenNanosLater, 100L));
      assertFalse(this.cache.isFresh(PLAN, 1920, 1080, sixteenNanosLater, 10L));
   }
}
