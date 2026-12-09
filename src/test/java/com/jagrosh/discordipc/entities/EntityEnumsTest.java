package com.jagrosh.discordipc.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class EntityEnumsTest {
   // --- DiscordBuild ---------------------------------------------------------------------------

   @Test
   void buildsAreLookedUpByOrdinal() {
      for (DiscordBuild build : DiscordBuild.values()) {
         assertEquals(build, DiscordBuild.from(build.ordinal()));
      }
   }

   @ParameterizedTest
   @ValueSource(ints = {-1, 4, 5, 100, Integer.MAX_VALUE, Integer.MIN_VALUE})
   void outOfRangeBuildOrdinalsMeanAnyBuild(int ordinal) {
      assertEquals(DiscordBuild.ANY, DiscordBuild.from(ordinal));
   }

   @Test
   void buildsAreLookedUpByApiEndpoint() {
      assertEquals(DiscordBuild.CANARY, DiscordBuild.from("//canary.discord.com/api"));
      assertEquals(DiscordBuild.PTB, DiscordBuild.from("//ptb.discord.com/api"));
      assertEquals(DiscordBuild.STABLE, DiscordBuild.from("//discord.com/api"));
   }

   @Test
   void unknownEndpointsMeanAnyBuild() {
      assertEquals(DiscordBuild.ANY, DiscordBuild.from("//example.com/api"));
      assertEquals(DiscordBuild.ANY, DiscordBuild.from(""));
   }

   @Test
   void aNullEndpointMeansAnyBuild() {
      assertEquals(DiscordBuild.ANY, DiscordBuild.from((String)null));
   }

   @Test
   void endpointMatchingIsExact() {
      assertEquals(DiscordBuild.ANY, DiscordBuild.from("//DISCORD.com/api"));
      assertEquals(DiscordBuild.ANY, DiscordBuild.from("https://discord.com/api"));
      assertEquals(DiscordBuild.ANY, DiscordBuild.from("//discord.com/api/"));
   }

   // --- ActivityType ---------------------------------------------------------------------------

   @Test
   void activityTypesMatchDiscordsNumericValues() {
      // The ordinal is sent on the wire as the activity "type".
      assertEquals(0, ActivityType.Playing.ordinal());
      assertEquals(1, ActivityType.Streaming.ordinal());
      assertEquals(2, ActivityType.Listening.ordinal());
      assertEquals(3, ActivityType.Watching.ordinal());
      assertEquals(4, ActivityType.Custom.ordinal());
      assertEquals(5, ActivityType.Competing.ordinal());
   }

   @Test
   void activityTypesAreLookedUpByOrdinal() {
      for (ActivityType type : ActivityType.values()) {
         assertEquals(type, ActivityType.from(type.ordinal()));
      }
   }

   @ParameterizedTest
   @ValueSource(ints = {-1, 6, 7, 99, Integer.MAX_VALUE})
   void outOfRangeActivityTypesDefaultToPlaying(int ordinal) {
      assertEquals(ActivityType.Playing, ActivityType.from(ordinal));
   }

   // --- StatusDisplayType ----------------------------------------------------------------------

   @Test
   void statusDisplayTypesMatchDiscordsNumericValues() {
      assertEquals(0, StatusDisplayType.Name.ordinal());
      assertEquals(1, StatusDisplayType.State.ordinal());
      assertEquals(2, StatusDisplayType.Details.ordinal());
   }

   @Test
   void statusDisplayTypesAreLookedUpByOrdinal() {
      for (StatusDisplayType type : StatusDisplayType.values()) {
         assertEquals(type, StatusDisplayType.from(type.ordinal()));
      }
   }

   @ParameterizedTest
   @ValueSource(ints = {-1, 3, 4, 99, Integer.MIN_VALUE})
   void outOfRangeStatusDisplayTypesDefaultToName(int ordinal) {
      assertEquals(StatusDisplayType.Name, StatusDisplayType.from(ordinal));
   }

   // --- PartyPrivacy ---------------------------------------------------------------------------

   @Test
   void partyPrivacyMatchesDiscordsNumericValues() {
      assertEquals(0, PartyPrivacy.Private.ordinal());
      assertEquals(1, PartyPrivacy.Public.ordinal());
   }

   @Test
   void partyPrivacyIsLookedUpByOrdinal() {
      assertEquals(PartyPrivacy.Private, PartyPrivacy.from(0));
      assertEquals(PartyPrivacy.Public, PartyPrivacy.from(1));
   }

   @ParameterizedTest
   @ValueSource(ints = {-1, 2, 3, 99, Integer.MAX_VALUE})
   void outOfRangePartyPrivacyDefaultsToPublic(int ordinal) {
      assertEquals(PartyPrivacy.Public, PartyPrivacy.from(ordinal));
   }
}
