package dev.oxygen.client.events;

public abstract class LocalPlayerTickPhaseEvent extends CancellableEvent {
   public static final class LocalPlayerTickEvent extends LocalPlayerTickPhaseEvent {
   }

   public static final class BeforePassengerCheck extends LocalPlayerTickPhaseEvent {
   }
}
