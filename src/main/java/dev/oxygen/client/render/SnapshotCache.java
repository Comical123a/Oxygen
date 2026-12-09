package dev.oxygen.client.render;

/**
 * Bookkeeping for the single cached blur snapshot: what it was built for and
 * when. Holds no GPU resources, so the freshness rules are unit testable.
 *
 * <p>A snapshot is reusable only if it was built for the same chain, at the
 * same source size, and is younger than the refresh interval.
 */
final class SnapshotCache {
   private boolean valid;
   private int levels;
   private float offset;
   private int sourceWidth;
   private int sourceHeight;
   private long timeNanos;

   /** Forget the snapshot; the next blur must build a new one. */
   void invalidate() {
      this.valid = false;
   }

   /** A refresh interval of 0 never reuses a snapshot. */
   boolean isFresh(KawasePlanner.Plan plan, int width, int height, long nowNanos, long refreshNanos) {
      return this.valid
         && this.levels == plan.levels()
         && this.offset == plan.offset()
         && this.sourceWidth == width
         && this.sourceHeight == height
         && nowNanos - this.timeNanos < refreshNanos;
   }

   void store(KawasePlanner.Plan plan, int width, int height, long nowNanos) {
      this.valid = true;
      this.levels = plan.levels();
      this.offset = plan.offset();
      this.sourceWidth = width;
      this.sourceHeight = height;
      this.timeNanos = nowNanos;
   }
}
