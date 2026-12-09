package dev.oxygen.client.media;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class MediaSnapshotTest {
   @Test
   void accessorsReturnTheComponents() {
      MediaSnapshot snapshot = new MediaSnapshot(MediaSnapshot.PLAYING, "Artist", "Title", 1_500L, 180_000L);
      assertEquals(MediaSnapshot.PLAYING, snapshot.playbackStatus());
      assertEquals("Artist", snapshot.artist());
      assertEquals("Title", snapshot.title());
      assertEquals(1_500L, snapshot.positionMillis());
      assertEquals(180_000L, snapshot.durationMillis());
   }

   @Test
   void thePlayingStatusIsFour() {
      assertEquals(4, MediaSnapshot.PLAYING);
   }

   @Test
   void theEmptySnapshotHasBlankTextAndZeroTimes() {
      MediaSnapshot empty = MediaSnapshot.empty();
      assertEquals(0, empty.playbackStatus());
      assertEquals("", empty.artist());
      assertEquals("", empty.title());
      assertEquals(0L, empty.positionMillis());
      assertEquals(0L, empty.durationMillis());
   }

   @Test
   void theEmptySnapshotIsNotPlaying() {
      assertNotEquals(MediaSnapshot.PLAYING, MediaSnapshot.empty().playbackStatus());
   }

   @Test
   void emptySnapshotsAreEqual() {
      assertEquals(MediaSnapshot.empty(), MediaSnapshot.empty());
      assertEquals(MediaSnapshot.empty().hashCode(), MediaSnapshot.empty().hashCode());
   }

   @Test
   void aNullArtistIsRejectedWithTheComponentName() {
      NullPointerException failure = assertThrows(NullPointerException.class,
         () -> new MediaSnapshot(0, null, "Title", 0L, 0L));
      assertEquals("artist", failure.getMessage());
   }

   @Test
   void aNullTitleIsRejectedWithTheComponentName() {
      NullPointerException failure = assertThrows(NullPointerException.class,
         () -> new MediaSnapshot(0, "Artist", null, 0L, 0L));
      assertEquals("title", failure.getMessage());
   }

   @Test
   void snapshotsWithTheSameComponentsAreEqual() {
      assertEquals(new MediaSnapshot(4, "A", "T", 1L, 2L), new MediaSnapshot(4, "A", "T", 1L, 2L));
   }

   @Test
   void snapshotsDifferWhenAnyComponentDiffers() {
      MediaSnapshot base = new MediaSnapshot(4, "A", "T", 1L, 2L);
      assertNotEquals(base, new MediaSnapshot(3, "A", "T", 1L, 2L));
      assertNotEquals(base, new MediaSnapshot(4, "B", "T", 1L, 2L));
      assertNotEquals(base, new MediaSnapshot(4, "A", "U", 1L, 2L));
      assertNotEquals(base, new MediaSnapshot(4, "A", "T", 9L, 2L));
      assertNotEquals(base, new MediaSnapshot(4, "A", "T", 1L, 9L));
   }
}
