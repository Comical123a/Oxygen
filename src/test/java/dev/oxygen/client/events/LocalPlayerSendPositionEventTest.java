package dev.oxygen.client.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class LocalPlayerSendPositionEventTest {
   private static LocalPlayerSendPositionEvent sample() {
      return new LocalPlayerSendPositionEvent(EventStage.Pre, 1.5, 64.0, -3.25, 90.0F, 15.0F, true);
   }

   @Test
   void defaultEventIsAPreStageEventAtTheOrigin() {
      LocalPlayerSendPositionEvent event = new LocalPlayerSendPositionEvent();
      assertEquals(EventStage.Pre, event.getStage());
      assertEquals(0.0, event.getX(), 0.0);
      assertEquals(0.0, event.getY(), 0.0);
      assertEquals(0.0, event.getZ(), 0.0);
      assertEquals(0.0F, event.getYaw(), 0.0F);
      assertEquals(0.0F, event.getPitch(), 0.0F);
      assertFalse(event.isOnGround());
      assertFalse(event.isModified());
      assertFalse(event.isCancelled());
   }

   @Test
   void constructorStoresTheCurrentValues() {
      LocalPlayerSendPositionEvent event = sample();
      assertEquals(1.5, event.getX(), 0.0);
      assertEquals(64.0, event.getY(), 0.0);
      assertEquals(-3.25, event.getZ(), 0.0);
      assertEquals(90.0F, event.getYaw(), 0.0F);
      assertEquals(15.0F, event.getPitch(), 0.0F);
      assertTrue(event.isOnGround());
   }

   @Test
   void currentYawAndPitchMatchTheirPlainGetters() {
      LocalPlayerSendPositionEvent event = sample();
      assertEquals(event.getYaw(), event.getCurrentYaw(), 0.0F);
      assertEquals(event.getPitch(), event.getCurrentPitch(), 0.0F);
      event.setYaw(10.0F);
      event.setPitch(-20.0F);
      assertEquals(10.0F, event.getCurrentYaw(), 0.0F);
      assertEquals(-20.0F, event.getCurrentPitch(), 0.0F);
   }

   @Test
   void constructorRemembersTheOriginalValues() {
      LocalPlayerSendPositionEvent event = sample();
      assertEquals(1.5, event.getOriginalX(), 0.0);
      assertEquals(64.0, event.getOriginalY(), 0.0);
      assertEquals(-3.25, event.getOriginalZ(), 0.0);
      assertEquals(90.0F, event.getOriginalYaw(), 0.0F);
      assertEquals(15.0F, event.getOriginalPitch(), 0.0F);
      assertTrue(event.wasOnGround());
   }

   @Test
   void settersChangeTheCurrentValuesButNeverTheOriginals() {
      LocalPlayerSendPositionEvent event = sample();
      event.setX(100.0);
      event.setY(200.0);
      event.setZ(300.0);
      event.setYaw(-45.0F);
      event.setPitch(30.0F);
      event.setOnGround(false);

      assertEquals(100.0, event.getX(), 0.0);
      assertEquals(200.0, event.getY(), 0.0);
      assertEquals(300.0, event.getZ(), 0.0);
      assertEquals(-45.0F, event.getYaw(), 0.0F);
      assertEquals(30.0F, event.getPitch(), 0.0F);
      assertFalse(event.isOnGround());

      assertEquals(1.5, event.getOriginalX(), 0.0);
      assertEquals(64.0, event.getOriginalY(), 0.0);
      assertEquals(-3.25, event.getOriginalZ(), 0.0);
      assertEquals(90.0F, event.getOriginalYaw(), 0.0F);
      assertEquals(15.0F, event.getOriginalPitch(), 0.0F);
      assertTrue(event.wasOnGround());
   }

   @Test
   void anUntouchedEventIsNotModified() {
      assertFalse(sample().isModified());
   }

   @Test
   void everySetterMarksTheEventModified() {
      List<Consumer<LocalPlayerSendPositionEvent>> setters = List.of(
         event -> event.setX(9.0),
         event -> event.setY(9.0),
         event -> event.setZ(9.0),
         event -> event.setYaw(9.0F),
         event -> event.setPitch(9.0F),
         event -> event.setOnGround(false),
         event -> event.setRotation(new float[] {9.0F, 9.0F})
      );
      for (int index = 0; index < setters.size(); index++) {
         LocalPlayerSendPositionEvent event = sample();
         setters.get(index).accept(event);
         assertTrue(event.isModified(), "setter #" + index);
      }
   }

   @Test
   void writingTheValueAlreadyThereStillCountsAsAModification() {
      // Unlike StepHeightEvent, this event flags the call itself rather than an actual change.
      LocalPlayerSendPositionEvent event = sample();
      event.setX(event.getX());
      assertTrue(event.isModified());
   }

   @Test
   void setRotationAppliesYawThenPitch() {
      LocalPlayerSendPositionEvent event = sample();
      event.setRotation(new float[] {123.0F, -45.0F});
      assertEquals(123.0F, event.getYaw(), 0.0F);
      assertEquals(-45.0F, event.getPitch(), 0.0F);
   }

   @Test
   void setRotationIgnoresNullAndWrongSizedArrays() {
      LocalPlayerSendPositionEvent event = sample();
      event.setRotation(null);
      event.setRotation(new float[0]);
      event.setRotation(new float[] {1.0F});
      event.setRotation(new float[] {1.0F, 2.0F, 3.0F});
      assertEquals(90.0F, event.getYaw(), 0.0F);
      assertEquals(15.0F, event.getPitch(), 0.0F);
      assertFalse(event.isModified());
   }

   @Test
   void copyConstructorStartsFromTheOtherEventsCurrentValues() {
      LocalPlayerSendPositionEvent source = sample();
      source.setX(10.0);
      source.setYaw(45.0F);
      source.setOnGround(false);

      LocalPlayerSendPositionEvent copy = new LocalPlayerSendPositionEvent(EventStage.Post, source);

      assertEquals(EventStage.Post, copy.getStage());
      assertEquals(10.0, copy.getX(), 0.0);
      assertEquals(45.0F, copy.getYaw(), 0.0F);
      assertFalse(copy.isOnGround());
      // The copy treats the source's current values as its own originals.
      assertEquals(10.0, copy.getOriginalX(), 0.0);
      assertEquals(45.0F, copy.getOriginalYaw(), 0.0F);
      assertFalse(copy.wasOnGround());
      assertFalse(copy.isModified());
   }

   @Test
   void copyConstructorDoesNotCarryOverTheCancelledState() {
      LocalPlayerSendPositionEvent source = sample();
      source.cancel();
      assertFalse(new LocalPlayerSendPositionEvent(EventStage.Post, source).isCancelled());
   }

   @Test
   void theEventCanBeCancelled() {
      LocalPlayerSendPositionEvent event = sample();
      event.cancel();
      assertTrue(event.isCancelled());
   }
}
