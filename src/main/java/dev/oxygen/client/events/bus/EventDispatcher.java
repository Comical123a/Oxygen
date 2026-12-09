package dev.oxygen.client.events.bus;

import dev.oxygen.client.events.Cancellable;

public interface EventDispatcher {
   void subscribe(Object subscriber);

   void unsubscribeStatic(Class<?> listenerClass);

   void unsubscribe(Object subscriber);

   void subscribeListener(EventListener listener);

   Cancellable postCancellable(Cancellable event);

   void unsubscribeListener(EventListener listener);

   Object post(Object event);

   void subscribeStatic(Class<?> listenerClass);
}
