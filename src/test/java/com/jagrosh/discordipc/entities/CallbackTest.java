package com.jagrosh.discordipc.entities;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

@SuppressWarnings({"rawtypes", "unchecked"})
class CallbackTest {
   private final Packet packet = new Packet(Packet.OpCode.FRAME, new JsonObject(), "UTF-8");

   @Test
   void aCallbackWithNoHandlersIsEmpty() {
      assertTrue(new Callback().isEmpty());
      assertTrue(new Callback(null).isEmpty());
      assertTrue(new Callback(null, null).isEmpty());
   }

   @Test
   void aCallbackWithAnyHandlerIsNotEmpty() {
      Consumer handler = ignored -> { };
      assertFalse(new Callback(handler).isEmpty());
      assertFalse(new Callback(null, handler).isEmpty());
      assertFalse(new Callback(handler, handler).isEmpty());
   }

   @Test
   void succeedPassesThePacketToTheSuccessHandler() {
      List<Object> received = new ArrayList<>();
      new Callback((Consumer)received::add).succeed(this.packet);
      assertEquals(1, received.size());
      assertSame(this.packet, received.get(0));
   }

   @Test
   void failPassesTheMessageToTheFailureHandler() {
      List<Object> received = new ArrayList<>();
      new Callback(null, (Consumer)received::add).fail("boom");
      assertEquals(List.of("boom"), received);
   }

   @Test
   void succeedDoesNotTouchTheFailureHandler() {
      List<Object> failures = new ArrayList<>();
      new Callback((Consumer)ignored -> { }, (Consumer)failures::add).succeed(this.packet);
      assertTrue(failures.isEmpty());
   }

   @Test
   void failDoesNotTouchTheSuccessHandler() {
      List<Object> successes = new ArrayList<>();
      new Callback((Consumer)successes::add, (Consumer)ignored -> { }).fail("boom");
      assertTrue(successes.isEmpty());
   }

   @Test
   void missingHandlersAreSkippedSilently() {
      Callback empty = new Callback();
      assertDoesNotThrow(() -> empty.succeed(this.packet));
      assertDoesNotThrow(() -> empty.fail("ignored"));
   }

   @Test
   void failureMessagesMayBeNull() {
      List<Object> received = new ArrayList<>();
      new Callback(null, (Consumer)received::add).fail(null);
      assertEquals(1, received.size());
      assertEquals(null, received.get(0));
   }
}
