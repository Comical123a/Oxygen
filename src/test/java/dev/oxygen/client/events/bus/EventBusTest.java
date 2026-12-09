package dev.oxygen.client.events.bus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.oxygen.client.events.Cancellable;
import dev.oxygen.client.events.CancellableEvent;
import dev.oxygen.client.events.EventHandler;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class EventBusTest {
   private final EventBus bus = new EventBus();
   private final List<String> calls = new ArrayList<>();

   // --- Event types ---------------------------------------------------------------------------

   static class Ping {
   }

   static class Pong {
   }

   static class BaseEvent {
   }

   static class DerivedEvent extends BaseEvent {
   }

   static final class StoppableEvent implements Cancellable {
      private boolean cancelled;

      @Override
      public boolean isCancelled() {
         return this.cancelled;
      }

      @Override
      public void setCancelled(boolean cancelled) {
         this.cancelled = cancelled;
      }
   }

   static final class FlaggedEvent extends CancellableEvent {
   }

   // --- Subscribers ---------------------------------------------------------------------------

   private final class PingSubscriber {
      private final String name;

      PingSubscriber(String name) {
         this.name = name;
      }

      @EventHandler
      void onPing(Ping ping) {
         EventBusTest.this.calls.add(this.name);
      }
   }

   private final class PongSubscriber {
      @EventHandler
      void onPong(Pong pong) {
         EventBusTest.this.calls.add("pong");
      }
   }

   private final class PongAndPing {
      @EventHandler
      void onPing(Ping ping) {
         EventBusTest.this.calls.add("ping");
      }

      @EventHandler
      void onPong(Pong pong) {
         EventBusTest.this.calls.add("pong");
      }
   }

   private final class PrioritisedSubscriber {
      @EventHandler(priority = -5)
      void low(Ping ping) {
         EventBusTest.this.calls.add("low");
      }

      @EventHandler
      void normal(Ping ping) {
         EventBusTest.this.calls.add("normal");
      }

      @EventHandler(priority = 10)
      void high(Ping ping) {
         EventBusTest.this.calls.add("high");
      }
   }

   private final class LowPrioritySubscriber {
      @EventHandler(priority = -1)
      void onPing(Ping ping) {
         EventBusTest.this.calls.add("low-subscriber");
      }
   }

   private final class HighPrioritySubscriber {
      @EventHandler(priority = 1)
      void onPing(Ping ping) {
         EventBusTest.this.calls.add("high-subscriber");
      }
   }

   private final class MisshapenSubscriber {
      @EventHandler
      int returnsAValue(Ping ping) {
         EventBusTest.this.calls.add("returnsAValue");
         return 1;
      }

      @EventHandler
      void takesNothing() {
         EventBusTest.this.calls.add("takesNothing");
      }

      @EventHandler
      void takesTwo(Ping first, Ping second) {
         EventBusTest.this.calls.add("takesTwo");
      }

      @EventHandler
      void takesAPrimitive(int value) {
         EventBusTest.this.calls.add("takesAPrimitive");
      }

      void notAnnotated(Ping ping) {
         EventBusTest.this.calls.add("notAnnotated");
      }

      @EventHandler
      void valid(Ping ping) {
         EventBusTest.this.calls.add("valid");
      }
   }

   private final class VisibilitySubscriber {
      @EventHandler
      private void privateHandler(Ping ping) {
         EventBusTest.this.calls.add("private");
      }

      @EventHandler
      void packagePrivateHandler(Ping ping) {
         EventBusTest.this.calls.add("package-private");
      }

      @EventHandler
      protected void protectedHandler(Ping ping) {
         EventBusTest.this.calls.add("protected");
      }

      @EventHandler
      public void publicHandler(Ping ping) {
         EventBusTest.this.calls.add("public");
      }
   }

   private class ParentSubscriber {
      @EventHandler
      void inherited(Ping ping) {
         EventBusTest.this.calls.add("inherited");
      }

      @EventHandler
      void overridden(Ping ping) {
         EventBusTest.this.calls.add("parent-version");
      }
   }

   private final class InheritingSubscriber extends ParentSubscriber {
      @EventHandler
      void own(Ping ping) {
         EventBusTest.this.calls.add("own");
      }
   }

   private final class OverridingSubscriber extends ParentSubscriber {
      @EventHandler
      @Override
      void overridden(Ping ping) {
         EventBusTest.this.calls.add("child-version");
      }
   }

   private final class BaseEventSubscriber {
      @EventHandler
      void onBase(BaseEvent event) {
         EventBusTest.this.calls.add("base");
      }
   }

   static final class StaticHandlers {
      static final List<String> CALLS = new ArrayList<>();

      @EventHandler
      static void onPing(Ping ping) {
         CALLS.add("static");
      }

      @EventHandler
      void onPong(Pong pong) {
         CALLS.add("instance");
      }
   }

   private final class CancellingSubscriber {
      @EventHandler(priority = 5)
      void first(StoppableEvent event) {
         EventBusTest.this.calls.add("first");
         event.cancel();
      }

      @EventHandler(priority = 1)
      void second(StoppableEvent event) {
         EventBusTest.this.calls.add("second");
      }
   }

   private final class ObservingSubscriber {
      @EventHandler(priority = 5)
      void first(StoppableEvent event) {
         EventBusTest.this.calls.add("first");
      }

      @EventHandler(priority = 1)
      void second(StoppableEvent event) {
         EventBusTest.this.calls.add("second");
      }
   }

   private final class FlaggedEventSubscriber {
      @EventHandler(priority = 5)
      void first(FlaggedEvent event) {
         EventBusTest.this.calls.add("first");
         event.cancel();
      }

      @EventHandler(priority = 1)
      void second(FlaggedEvent event) {
         EventBusTest.this.calls.add("second");
      }
   }

   static final class CountingSubscriber {
      private final AtomicInteger counter;

      CountingSubscriber(AtomicInteger counter) {
         this.counter = counter;
      }

      @EventHandler
      void onPing(Ping ping) {
         this.counter.incrementAndGet();
      }
   }

   private static final class RecordingListener implements EventListener {
      private final Class<?> eventType;
      private final int priority;
      private final List<Object> received = new ArrayList<>();

      RecordingListener(Class<?> eventType, int priority) {
         this.eventType = eventType;
         this.priority = priority;
      }

      @Override
      public boolean isStatic() {
         return false;
      }

      @Override
      public Class<?> getEventType() {
         return this.eventType;
      }

      @Override
      public int getPriority() {
         return this.priority;
      }

      @Override
      public void call(Object event) {
         this.received.add(event);
      }
   }

   private static final class LabelledListener implements EventListener {
      private final String label;
      private final int priority;
      private final List<String> order;

      LabelledListener(String label, int priority, List<String> order) {
         this.label = label;
         this.priority = priority;
         this.order = order;
      }

      @Override
      public boolean isStatic() {
         return false;
      }

      @Override
      public Class<?> getEventType() {
         return Ping.class;
      }

      @Override
      public int getPriority() {
         return this.priority;
      }

      @Override
      public void call(Object event) {
         this.order.add(this.label);
      }
   }

   // --- Basic delivery ------------------------------------------------------------------------

   @Test
   void postDeliversTheEventToASubscribedInstance() {
      this.bus.subscribe(new PingSubscriber("a"));
      this.bus.post(new Ping());
      assertEquals(List.of("a"), this.calls);
   }

   @Test
   void postReturnsTheEventItWasGiven() {
      Ping ping = new Ping();
      assertSame(ping, this.bus.post(ping));
   }

   @Test
   void postingWithoutListenersIsHarmlessAndStillReturnsTheEvent() {
      Ping ping = new Ping();
      assertSame(ping, this.bus.post(ping));
      assertTrue(this.calls.isEmpty());
   }

   @Test
   void listenersOnlyReceiveTheEventTypeTheyDeclared() {
      this.bus.subscribe(new PingSubscriber("ping"));
      this.bus.subscribe(new PongSubscriber());
      this.bus.post(new Pong());
      assertEquals(List.of("pong"), this.calls);
   }

   @Test
   void everySubscriberOfAnEventTypeIsCalled() {
      this.bus.subscribe(new PingSubscriber("a"));
      this.bus.subscribe(new PingSubscriber("b"));
      this.bus.subscribe(new PingSubscriber("c"));
      this.bus.post(new Ping());
      assertEquals(List.of("a", "b", "c"), this.calls);
   }

   @Test
   void eachPostIsDeliveredAgain() {
      this.bus.subscribe(new PingSubscriber("a"));
      this.bus.post(new Ping());
      this.bus.post(new Ping());
      assertEquals(List.of("a", "a"), this.calls);
   }

   @Test
   void dispatchUsesTheExactEventClassNotItsSupertypes() {
      // A listener for a base class is NOT called for subclass events; listeners are keyed by exact type.
      this.bus.subscribe(new BaseEventSubscriber());
      this.bus.post(new DerivedEvent());
      assertTrue(this.calls.isEmpty());
      this.bus.post(new BaseEvent());
      assertEquals(List.of("base"), this.calls);
   }

   @Test
   void nullSubscribersAndEventsAreRejected() {
      assertThrows(NullPointerException.class, () -> this.bus.subscribe(null));
      assertThrows(NullPointerException.class, () -> this.bus.unsubscribe(null));
      assertThrows(NullPointerException.class, () -> this.bus.post(null));
   }

   // --- Priority ------------------------------------------------------------------------------

   @Test
   void higherPriorityHandlersRunFirst() {
      this.bus.subscribe(new PrioritisedSubscriber());
      this.bus.post(new Ping());
      assertEquals(List.of("high", "normal", "low"), this.calls);
   }

   @Test
   void priorityOrdersHandlersAcrossDifferentSubscribers() {
      this.bus.subscribe(new LowPrioritySubscriber());
      this.bus.subscribe(new PingSubscriber("default"));
      this.bus.subscribe(new HighPrioritySubscriber());
      this.bus.post(new Ping());
      assertEquals(List.of("high-subscriber", "default", "low-subscriber"), this.calls);
   }

   @Test
   void equalPriorityHandlersRunInSubscriptionOrder() {
      this.bus.subscribe(new PingSubscriber("first"));
      this.bus.subscribe(new PingSubscriber("second"));
      this.bus.subscribe(new PingSubscriber("third"));
      this.bus.post(new Ping());
      assertEquals(List.of("first", "second", "third"), this.calls);
   }

   @Test
   void aLaterSubscriberWithHigherPriorityJumpsTheQueue() {
      this.bus.subscribe(new PingSubscriber("early"));
      this.bus.subscribe(new HighPrioritySubscriber());
      this.bus.post(new Ping());
      assertEquals(List.of("high-subscriber", "early"), this.calls);
   }

   // --- Unsubscribing -------------------------------------------------------------------------

   @Test
   void unsubscribeStopsDelivery() {
      PingSubscriber subscriber = new PingSubscriber("a");
      this.bus.subscribe(subscriber);
      this.bus.unsubscribe(subscriber);
      this.bus.post(new Ping());
      assertTrue(this.calls.isEmpty());
   }

   @Test
   void unsubscribingOneSubscriberLeavesTheOthersAlone() {
      PingSubscriber first = new PingSubscriber("first");
      PingSubscriber second = new PingSubscriber("second");
      this.bus.subscribe(first);
      this.bus.subscribe(second);
      this.bus.unsubscribe(first);
      this.bus.post(new Ping());
      assertEquals(List.of("second"), this.calls);
   }

   @Test
   void unsubscribingAnInstanceThatWasNeverSubscribedIsHarmless() {
      this.bus.subscribe(new PingSubscriber("kept"));
      this.bus.unsubscribe(new PingSubscriber("stranger"));
      this.bus.post(new Ping());
      assertEquals(List.of("kept"), this.calls);
   }

   @Test
   void aSubscriberCanBeResubscribedAfterUnsubscribing() {
      PingSubscriber subscriber = new PingSubscriber("a");
      this.bus.subscribe(subscriber);
      this.bus.unsubscribe(subscriber);
      this.bus.subscribe(subscriber);
      this.bus.post(new Ping());
      assertEquals(List.of("a"), this.calls);
   }

   @Test
   void unsubscribingAllHandlersOfASubscriberCoversEveryEventType() {
      PongAndPing both = new PongAndPing();
      this.bus.subscribe(both);
      this.bus.post(new Ping());
      this.bus.post(new Pong());
      assertEquals(List.of("ping", "pong"), this.calls);
      this.calls.clear();
      this.bus.unsubscribe(both);
      this.bus.post(new Ping());
      this.bus.post(new Pong());
      assertTrue(this.calls.isEmpty());
   }

   // --- Duplicate subscription (current behavior) ----------------------------------------------

   @Test
   void subscribingTheSameInstanceTwiceRegistersItTwice() {
      // Subscription is not idempotent: callers must not subscribe an instance that is already subscribed.
      PingSubscriber subscriber = new PingSubscriber("a");
      this.bus.subscribe(subscriber);
      this.bus.subscribe(subscriber);
      this.bus.post(new Ping());
      assertEquals(List.of("a", "a"), this.calls);
   }

   @Test
   void eachUnsubscribeRemovesOneRegistration() {
      PingSubscriber subscriber = new PingSubscriber("a");
      this.bus.subscribe(subscriber);
      this.bus.subscribe(subscriber);
      this.bus.unsubscribe(subscriber);
      this.bus.post(new Ping());
      assertEquals(List.of("a"), this.calls);
      this.calls.clear();
      this.bus.unsubscribe(subscriber);
      this.bus.post(new Ping());
      assertTrue(this.calls.isEmpty());
   }

   // --- Which methods count as handlers -------------------------------------------------------

   @Test
   void onlyWellFormedAnnotatedMethodsAreRegistered() {
      this.bus.subscribe(new MisshapenSubscriber());
      this.bus.post(new Ping());
      assertEquals(List.of("valid"), this.calls);
   }

   @Test
   void handlersOfAnyVisibilityAreInvoked() {
      this.bus.subscribe(new VisibilitySubscriber());
      this.bus.post(new Ping());
      assertEquals(4, this.calls.size());
      assertTrue(this.calls.containsAll(List.of("private", "package-private", "protected", "public")));
   }

   @Test
   void handlersDeclaredOnSuperclassesAreRegistered() {
      this.bus.subscribe(new InheritingSubscriber());
      this.bus.post(new Ping());
      assertEquals(3, this.calls.size());
      assertEquals(Set.of("inherited", "parent-version", "own"), new HashSet<>(this.calls));
   }

   @Test
   void anOverriddenHandlerFiresOncePerEvent() {
      this.bus.subscribe(new OverridingSubscriber());
      this.bus.post(new Ping());
      assertEquals(2, this.calls.size());
      assertEquals(Set.of("inherited", "child-version"), new HashSet<>(this.calls));
   }

   // --- Static subscription -------------------------------------------------------------------

   @Test
   void subscribeStaticRegistersOnlyStaticHandlers() {
      StaticHandlers.CALLS.clear();
      this.bus.subscribeStatic(StaticHandlers.class);
      this.bus.post(new Ping());
      this.bus.post(new Pong());
      assertEquals(List.of("static"), StaticHandlers.CALLS);
   }

   @Test
   void unsubscribeStaticStopsStaticHandlers() {
      StaticHandlers.CALLS.clear();
      this.bus.subscribeStatic(StaticHandlers.class);
      this.bus.unsubscribeStatic(StaticHandlers.class);
      this.bus.post(new Ping());
      assertTrue(StaticHandlers.CALLS.isEmpty());
   }

   @Test
   void subscribingAnInstanceAlsoRegistersItsStaticHandlers() {
      StaticHandlers.CALLS.clear();
      this.bus.subscribe(new StaticHandlers());
      this.bus.post(new Ping());
      this.bus.post(new Pong());
      assertEquals(2, StaticHandlers.CALLS.size());
      assertTrue(StaticHandlers.CALLS.containsAll(List.of("static", "instance")));
   }

   // --- Custom listeners ----------------------------------------------------------------------

   @Test
   void customListenersAreSubscribedByTheirEventType() {
      RecordingListener pings = new RecordingListener(Ping.class, 0);
      RecordingListener pongs = new RecordingListener(Pong.class, 0);
      this.bus.subscribeListener(pings);
      this.bus.subscribeListener(pongs);
      Ping ping = new Ping();
      this.bus.post(ping);
      assertEquals(List.of(ping), pings.received);
      assertTrue(pongs.received.isEmpty());
   }

   @Test
   void customListenersFollowPriorityOrdering() {
      List<String> order = new ArrayList<>();
      this.bus.subscribeListener(new LabelledListener("zero", 0, order));
      this.bus.subscribeListener(new LabelledListener("seven-a", 7, order));
      this.bus.subscribeListener(new LabelledListener("minus-three", -3, order));
      this.bus.subscribeListener(new LabelledListener("seven-b", 7, order));
      this.bus.post(new Ping());
      assertEquals(List.of("seven-a", "seven-b", "zero", "minus-three"), order);
   }

   @Test
   void unsubscribeListenerRemovesIt() {
      RecordingListener listener = new RecordingListener(Ping.class, 0);
      this.bus.subscribeListener(listener);
      this.bus.unsubscribeListener(listener);
      this.bus.post(new Ping());
      assertTrue(listener.received.isEmpty());
   }

   @Test
   void unsubscribingAListenerForATypeWithNoListenersIsHarmless() {
      this.bus.unsubscribeListener(new RecordingListener(Ping.class, 0));
      this.bus.post(new Ping());
      assertTrue(this.calls.isEmpty());
   }

   // --- Cancellable events --------------------------------------------------------------------

   @Test
   void postCancellableReturnsTheEventItWasGiven() {
      StoppableEvent event = new StoppableEvent();
      assertSame(event, this.bus.postCancellable(event));
   }

   @Test
   void postCancellableStopsAtTheFirstListenerThatCancels() {
      this.bus.subscribe(new CancellingSubscriber());
      StoppableEvent event = new StoppableEvent();
      this.bus.postCancellable(event);
      assertTrue(event.isCancelled());
      assertEquals(List.of("first"), this.calls);
   }

   @Test
   void postCancellableRunsEveryListenerWhenNobodyCancels() {
      this.bus.subscribe(new ObservingSubscriber());
      StoppableEvent event = new StoppableEvent();
      this.bus.postCancellable(event);
      assertFalse(event.isCancelled());
      assertEquals(List.of("first", "second"), this.calls);
   }

   @Test
   void postCancellableClearsAStaleCancelledFlagBeforeDispatching() {
      this.bus.subscribe(new ObservingSubscriber());
      StoppableEvent event = new StoppableEvent();
      event.cancel();
      this.bus.postCancellable(event);
      assertFalse(event.isCancelled());
      assertEquals(List.of("first", "second"), this.calls);
   }

   @Test
   void postCancellableLeavesTheEventAloneWhenNobodyListens() {
      // With no listeners the cancelled flag is not reset, so a pre-cancelled event stays cancelled.
      StoppableEvent event = new StoppableEvent();
      event.cancel();
      this.bus.postCancellable(event);
      assertTrue(event.isCancelled());
   }

   @Test
   void plainPostDoesNotStopWhenAnEventIsCancelled() {
      // post() is used for CancellableEvent subclasses; every listener still runs and the caller checks the flag.
      this.bus.subscribe(new FlaggedEventSubscriber());
      FlaggedEvent event = new FlaggedEvent();
      this.bus.post(event);
      assertTrue(event.isCancelled());
      assertEquals(List.of("first", "second"), this.calls);
   }

   // --- Concurrency ---------------------------------------------------------------------------

   @Test
   void subscriptionsFromSeveralThreadsAreAllRegistered() throws Exception {
      int threads = 4;
      int perThread = 50;
      AtomicInteger delivered = new AtomicInteger();
      ExecutorService pool = Executors.newFixedThreadPool(threads);
      try {
         List<Future<?>> futures = new ArrayList<>();
         for (int thread = 0; thread < threads; thread++) {
            futures.add(pool.submit(() -> {
               for (int index = 0; index < perThread; index++) {
                  this.bus.subscribe(new CountingSubscriber(delivered));
               }
            }));
         }
         for (Future<?> future : futures) {
            future.get(30, TimeUnit.SECONDS);
         }
      } finally {
         pool.shutdownNow();
      }
      this.bus.post(new Ping());
      assertEquals(threads * perThread, delivered.get());
   }

   @Test
   void postingWhileSubscribingNeverFailsOrSkipsAStableListener() throws Exception {
      AtomicInteger stable = new AtomicInteger();
      this.bus.subscribe(new CountingSubscriber(stable));
      AtomicInteger noise = new AtomicInteger();
      ExecutorService pool = Executors.newSingleThreadExecutor();
      int posts = 200;
      try {
         Future<?> churn = pool.submit(() -> {
            for (int index = 0; index < 50; index++) {
               CountingSubscriber transientSubscriber = new CountingSubscriber(noise);
               this.bus.subscribe(transientSubscriber);
               this.bus.unsubscribe(transientSubscriber);
            }
         });
         for (int index = 0; index < posts; index++) {
            this.bus.post(new Ping());
         }
         churn.get(30, TimeUnit.SECONDS);
      } finally {
         pool.shutdownNow();
      }
      assertEquals(posts, stable.get());
   }
}
