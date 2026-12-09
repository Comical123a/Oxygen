package com.jagrosh.discordipc;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jagrosh.discordipc.entities.ActivityType;
import com.jagrosh.discordipc.entities.RichPresence;
import com.jagrosh.discordipc.entities.StatusDisplayType;
import com.jagrosh.discordipc.entities.User;
import com.jagrosh.discordipc.entities.pipe.PipeStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class IPCClientTest {
   private static final long CLIENT_ID = 123456789L;

   private static RichPresence presence() {
      return new RichPresence.Builder()
         .setActivityType(ActivityType.Playing)
         .setStatusDisplayType(StatusDisplayType.Name)
         .build();
   }

   // --- Construction --------------------------------------------------------------------------

   @Test
   void theSimplestConstructorOnlyTakesTheClientId() {
      IPCClient client = new IPCClient(CLIENT_ID);
      assertEquals(CLIENT_ID, client.getClientID());
      assertFalse(client.isDebugMode());
      assertFalse(client.isVerboseLogging());
      assertFalse(client.isAutoRegister());
      assertNull(client.getApplicationId());
      assertNull(client.getOptionalSteamId());
   }

   @Test
   void theFullConstructorStoresEveryArgument() {
      IPCClient client = new IPCClient(CLIENT_ID, true, true, true, "app-id", "steam-id");
      assertEquals(CLIENT_ID, client.getClientID());
      assertTrue(client.isDebugMode());
      assertTrue(client.isVerboseLogging());
      assertTrue(client.isAutoRegister());
      assertEquals("app-id", client.getApplicationId());
      assertEquals("steam-id", client.getOptionalSteamId());
   }

   @Test
   void theDebugOverloadEnablesDebugOnly() {
      IPCClient client = new IPCClient(CLIENT_ID, true);
      assertTrue(client.isDebugMode());
      assertFalse(client.isVerboseLogging());
      assertFalse(client.isAutoRegister());
   }

   @Test
   void theDebugAndVerboseOverloadSetsBothFlags() {
      IPCClient client = new IPCClient(CLIENT_ID, true, true);
      assertTrue(client.isDebugMode());
      assertTrue(client.isVerboseLogging());
      assertFalse(client.isAutoRegister());
   }

   @Test
   void theAutoRegisterOverloadsPassTheApplicationId() {
      IPCClient client = new IPCClient(CLIENT_ID, true, "app-id");
      assertTrue(client.isAutoRegister());
      assertEquals("app-id", client.getApplicationId());
      assertNull(client.getOptionalSteamId());
      assertFalse(client.isDebugMode());
   }

   @Test
   void theAutoRegisterOverloadWithASteamIdKeepsIt() {
      IPCClient client = new IPCClient(CLIENT_ID, true, "app-id", "steam-id");
      assertTrue(client.isAutoRegister());
      assertEquals("steam-id", client.getOptionalSteamId());
   }

   @Test
   void theDebugAutoRegisterOverloadsLeaveVerboseLoggingOff() {
      IPCClient withSteam = new IPCClient(CLIENT_ID, true, true, "app-id", "steam-id");
      assertTrue(withSteam.isDebugMode());
      assertFalse(withSteam.isVerboseLogging());
      assertEquals("steam-id", withSteam.getOptionalSteamId());
      IPCClient withoutSteam = new IPCClient(CLIENT_ID, true, true, "app-id");
      assertTrue(withoutSteam.isAutoRegister());
      assertNull(withoutSteam.getOptionalSteamId());
      assertFalse(withoutSteam.isVerboseLogging());
   }

   @Test
   void theVerboseOverloadWithAutoRegisterKeepsAllFlags() {
      IPCClient client = new IPCClient(CLIENT_ID, false, true, true, "app-id");
      assertFalse(client.isDebugMode());
      assertTrue(client.isVerboseLogging());
      assertTrue(client.isAutoRegister());
      assertEquals("app-id", client.getApplicationId());
   }

   // --- Settings ------------------------------------------------------------------------------

   @Test
   void theEncodingDefaultsToUtf8AndCanBeChanged() {
      IPCClient client = new IPCClient(CLIENT_ID);
      assertEquals("UTF-8", client.getEncoding());
      client.setEncoding("UTF-16LE");
      assertEquals("UTF-16LE", client.getEncoding());
   }

   @Test
   void debugAndVerboseLoggingCanBeToggled() {
      IPCClient client = new IPCClient(CLIENT_ID);
      client.setDebugMode(true);
      client.setVerboseLogging(true);
      assertTrue(client.isDebugMode());
      assertTrue(client.isVerboseLogging());
      client.setDebugMode(false);
      client.setVerboseLogging(false);
      assertFalse(client.isDebugMode());
      assertFalse(client.isVerboseLogging());
   }

   @Test
   void theCallersLoggerIsUsedUnlessOneIsForced() {
      IPCClient client = new IPCClient(CLIENT_ID);
      Logger callers = LoggerFactory.getLogger("callers");
      Logger forced = LoggerFactory.getLogger("forced");
      assertSame(callers, client.getCurrentLogger(callers));
      client.setForcedLogger(forced);
      assertSame(forced, client.getCurrentLogger(callers));
      client.setForcedLogger(null);
      assertSame(callers, client.getCurrentLogger(callers));
   }

   @Test
   void aListenerCanBeSetBeforeConnecting() {
      IPCClient client = new IPCClient(CLIENT_ID);
      assertDoesNotThrow(() -> client.setListener(null));
   }

   // --- Disconnected state --------------------------------------------------------------------

   @Test
   void anUnconnectedClientIsUninitialized() {
      IPCClient client = new IPCClient(CLIENT_ID);
      assertEquals(PipeStatus.UNINITIALIZED, client.getStatus());
      assertNull(client.getDiscordBuild());
      assertNull(client.getCurrentUser());
   }

   @Test
   void sendingPresenceWhileDisconnectedFailsWithTheClientId() {
      IPCClient client = new IPCClient(CLIENT_ID);
      IllegalStateException failure = assertThrows(IllegalStateException.class, () -> client.sendRichPresence(presence()));
      assertEquals("IPCClient (ID: " + CLIENT_ID + ") is not connected!", failure.getMessage());
   }

   @Test
   void clearingPresenceWhileDisconnectedAlsoFails() {
      IPCClient client = new IPCClient(CLIENT_ID);
      assertThrows(IllegalStateException.class, () -> client.sendRichPresence(null));
   }

   @ParameterizedTest
   @EnumSource(IPCClient.Event.class)
   void subscribingWhileDisconnectedFails(IPCClient.Event event) {
      IPCClient client = new IPCClient(CLIENT_ID);
      assertThrows(IllegalStateException.class, () -> client.subscribe(event));
   }

   @Test
   void respondingToAJoinRequestWhileDisconnectedFails() {
      IPCClient client = new IPCClient(CLIENT_ID);
      User user = new User("alice", null, "0", 1L, null);
      assertThrows(IllegalStateException.class, () -> client.respondToJoinRequest(user, IPCClient.ApprovalMode.ACCEPT));
      assertThrows(IllegalStateException.class, () -> client.respondToJoinRequest(null, IPCClient.ApprovalMode.DENY));
   }

   @Test
   void closingAnUnconnectedClientFails() {
      IPCClient client = new IPCClient(CLIENT_ID);
      assertThrows(IllegalStateException.class, client::close);
   }

   @Test
   void registeringAnApplicationWithoutAPipeDoesNothing() {
      IPCClient client = new IPCClient(CLIENT_ID);
      assertDoesNotThrow(() -> client.registerApp("app-id", "command"));
      assertDoesNotThrow(() -> client.registerSteamGame("app-id", "steam-id"));
   }

   // --- Event ---------------------------------------------------------------------------------

   @Test
   void aMissingEventNameMeansTheNullEvent() {
      assertEquals(IPCClient.Event.NULL, IPCClient.Event.of(null));
   }

   @ParameterizedTest
   @EnumSource(value = IPCClient.Event.class, mode = EnumSource.Mode.EXCLUDE, names = "UNKNOWN")
   void eventsAreParsedFromTheirNamesIgnoringCase(IPCClient.Event event) {
      assertEquals(event, IPCClient.Event.of(event.name()));
      assertEquals(event, IPCClient.Event.of(event.name().toLowerCase()));
      assertEquals(event, IPCClient.Event.of(event.name().toUpperCase()));
   }

   @Test
   void unrecognizedEventNamesAreUnknown() {
      assertEquals(IPCClient.Event.UNKNOWN, IPCClient.Event.of("SOMETHING_NEW"));
      assertEquals(IPCClient.Event.UNKNOWN, IPCClient.Event.of(""));
      assertEquals(IPCClient.Event.UNKNOWN, IPCClient.Event.of(" READY"));
   }

   @Test
   void theLiteralNameUnknownIsStillUnknown() {
      assertEquals(IPCClient.Event.UNKNOWN, IPCClient.Event.of("UNKNOWN"));
   }

   @Test
   void onlyTheActivityEventsCanBeSubscribedTo() {
      for (IPCClient.Event event : IPCClient.Event.values()) {
         boolean expected = event == IPCClient.Event.ACTIVITY_JOIN
            || event == IPCClient.Event.ACTIVITY_SPECTATE
            || event == IPCClient.Event.ACTIVITY_JOIN_REQUEST;
         assertEquals(expected, event.isSubscribable(), event.name());
      }
   }

   @Test
   void approvalModesAreAcceptAndDeny() {
      assertEquals(2, IPCClient.ApprovalMode.values().length);
      assertEquals(IPCClient.ApprovalMode.ACCEPT, IPCClient.ApprovalMode.valueOf("ACCEPT"));
      assertEquals(IPCClient.ApprovalMode.DENY, IPCClient.ApprovalMode.valueOf("DENY"));
   }
}
