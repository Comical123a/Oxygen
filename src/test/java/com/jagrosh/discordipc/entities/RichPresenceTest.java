package com.jagrosh.discordipc.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

class RichPresenceTest {
   private static RichPresence.Builder builder() {
      return new RichPresence.Builder()
         .setActivityType(ActivityType.Playing)
         .setStatusDisplayType(StatusDisplayType.Name);
   }

   private static JsonArray buttons(int count) {
      JsonArray array = new JsonArray();
      for (int index = 0; index < count; index++) {
         JsonObject button = new JsonObject();
         button.addProperty("label", "b" + index);
         button.addProperty("url", "https://example.com/" + index);
         array.add(button);
      }
      return array;
   }

   private static RichPresence.Builder full() {
      return new RichPresence.Builder()
         .setActivityType(ActivityType.Listening)
         .setStatusDisplayType(StatusDisplayType.State)
         .setState("In a party")
         .setStateUrl("https://example.com/state")
         .setDetails("Ranked")
         .setDetailsUrl("https://example.com/details")
         .setName("Oxygen")
         .setStartTimestamp(1_700_000_000L)
         .setEndTimestamp(1_700_003_600L)
         .setLargeImage("large-key", "Large text", "https://example.com/large")
         .setSmallImage("small-key", "Small text", "https://example.com/small")
         .setParty("party-1", 2, 4, PartyPrivacy.Private)
         .setMatchSecret("match")
         .setJoinSecret("join")
         .setSpectateSecret("spectate")
         .setButtons(buttons(2))
         .setInstance(true);
   }

   private static JsonObject parse(String json) {
      return JsonParser.parseString(json).getAsJsonObject();
   }

   private static JsonArray array(String json) {
      return JsonParser.parseString(json).getAsJsonArray();
   }

   private static JsonObject json(RichPresence.Builder builder) {
      return builder.build().toJson();
   }

   // --- Core fields ---------------------------------------------------------------------------

   @Test
   void aMinimalPresenceOnlyCarriesTheTypesAndInstanceFlag() {
      assertEquals(parse("{\"type\":0,\"status_display_type\":0,\"instance\":false}"), json(builder()));
   }

   @Test
   void theActivityTypeIsSentAsItsOrdinal() {
      for (ActivityType type : ActivityType.values()) {
         JsonObject json = json(builder().setActivityType(type));
         assertEquals(type.ordinal(), json.get("type").getAsInt(), type.name());
      }
   }

   @Test
   void theStatusDisplayTypeIsSentAsItsOrdinal() {
      for (StatusDisplayType type : StatusDisplayType.values()) {
         JsonObject json = json(builder().setStatusDisplayType(type));
         assertEquals(type.ordinal(), json.get("status_display_type").getAsInt(), type.name());
      }
   }

   @Test
   void theInstanceFlagIsAlwaysSent() {
      assertTrue(json(builder().setInstance(true)).get("instance").getAsBoolean());
      assertFalse(json(builder().setInstance(false)).get("instance").getAsBoolean());
   }

   // --- State, details, name ------------------------------------------------------------------

   @Test
   void stateDetailsAndNameAreSentWhenSet() {
      JsonObject json = json(builder().setState("In menu").setDetails("Browsing").setName("Oxygen"));
      assertEquals("In menu", json.get("state").getAsString());
      assertEquals("Browsing", json.get("details").getAsString());
      assertEquals("Oxygen", json.get("name").getAsString());
   }

   @Test
   void nullAndEmptyTextIsLeftOut() {
      JsonObject json = json(builder().setState("").setDetails(null).setName(""));
      assertFalse(json.has("state"));
      assertFalse(json.has("details"));
      assertFalse(json.has("name"));
   }

   @Test
   void theStateUrlIsOnlySentTogetherWithState() {
      assertFalse(json(builder().setStateUrl("https://example.com")).has("state_url"));
      assertFalse(json(builder().setState("").setStateUrl("https://example.com")).has("state_url"));
      JsonObject json = json(builder().setState("Hi").setStateUrl("https://example.com"));
      assertEquals("https://example.com", json.get("state_url").getAsString());
   }

   @Test
   void theDetailsUrlIsOnlySentTogetherWithDetails() {
      assertFalse(json(builder().setDetailsUrl("https://example.com")).has("details_url"));
      JsonObject json = json(builder().setDetails("Hi").setDetailsUrl("https://example.com"));
      assertEquals("https://example.com", json.get("details_url").getAsString());
   }

   @Test
   void anEmptyUrlIsLeftOut() {
      JsonObject json = json(builder().setState("Hi").setStateUrl("").setDetails("Hi").setDetailsUrl(""));
      assertFalse(json.has("state_url"));
      assertFalse(json.has("details_url"));
   }

   // --- Timestamps ----------------------------------------------------------------------------

   @Test
   void aStartTimestampCreatesTheTimestampsObject() {
      JsonObject json = json(builder().setStartTimestamp(1_700_000_000L));
      assertEquals(parse("{\"start\":1700000000}"), json.getAsJsonObject("timestamps"));
   }

   @Test
   void anEndAfterTheStartIsSentToo() {
      JsonObject json = json(builder().setStartTimestamp(1_000L).setEndTimestamp(2_000L));
      assertEquals(parse("{\"start\":1000,\"end\":2000}"), json.getAsJsonObject("timestamps"));
   }

   @Test
   void anEndAtOrBeforeTheStartIsDropped() {
      JsonObject same = json(builder().setStartTimestamp(1_000L).setEndTimestamp(1_000L));
      JsonObject before = json(builder().setStartTimestamp(1_000L).setEndTimestamp(500L));
      assertFalse(same.getAsJsonObject("timestamps").has("end"));
      assertFalse(before.getAsJsonObject("timestamps").has("end"));
   }

   @Test
   void anEndWithoutAStartSendsNoTimestamps() {
      assertFalse(json(builder().setEndTimestamp(5_000L)).has("timestamps"));
   }

   @Test
   void aNonPositiveStartMeansNoTimestamps() {
      assertFalse(json(builder().setStartTimestamp(0L).setEndTimestamp(9_000L)).has("timestamps"));
      assertFalse(json(builder().setStartTimestamp(-5L)).has("timestamps"));
   }

   // --- Assets --------------------------------------------------------------------------------

   @Test
   void aLargeImageKeyCreatesTheAssetsObject() {
      JsonObject json = json(builder().setLargeImage("key"));
      assertEquals(parse("{\"large_image\":\"key\"}"), json.getAsJsonObject("assets"));
   }

   @Test
   void largeImageTextAndUrlAreSentWithTheKey() {
      JsonObject json = json(builder().setLargeImage("key", "Tooltip", "https://example.com/large"));
      assertEquals(
         parse("{\"large_image\":\"key\",\"large_text\":\"Tooltip\",\"large_url\":\"https://example.com/large\"}"),
         json.getAsJsonObject("assets")
      );
   }

   @Test
   void emptyLargeImageTextAndUrlAreLeftOut() {
      JsonObject assets = json(builder().setLargeImage("key", "", "")).getAsJsonObject("assets");
      assertEquals(parse("{\"large_image\":\"key\"}"), assets);
   }

   @Test
   void largeImageTextWithoutAKeyIsIgnored() {
      assertFalse(json(builder().setLargeImage(null, "Tooltip", "https://example.com")).has("assets"));
      assertFalse(json(builder().setLargeImage("", "Tooltip", "https://example.com")).has("assets"));
   }

   @Test
   void smallImageDetailsAreSentAlongsideALargeImage() {
      JsonObject assets = json(builder()
         .setLargeImage("large")
         .setSmallImage("small", "Small tip", "https://example.com/small"))
         .getAsJsonObject("assets");
      assertEquals("small", assets.get("small_image").getAsString());
      assertEquals("Small tip", assets.get("small_text").getAsString());
      assertEquals("https://example.com/small", assets.get("small_url").getAsString());
   }

   @Test
   void emptySmallImageTextAndUrlAreLeftOut() {
      JsonObject assets = json(builder().setLargeImage("large").setSmallImage("small", "", ""))
         .getAsJsonObject("assets");
      assertEquals(parse("{\"large_image\":\"large\",\"small_image\":\"small\"}"), assets);
   }

   @Test
   void aSmallImageWithoutALargeImageIsNotSent() {
      // The assets object is only attached when a large image exists, so a lone small image is dropped.
      assertFalse(json(builder().setSmallImage("small", "tip", "https://example.com")).has("assets"));
   }

   @Test
   void largeImageConvenienceSettersFillTheMatchingFields() {
      JsonObject tooltip = json(builder().setLargeImageWithTooltip("k", "t")).getAsJsonObject("assets");
      assertEquals(parse("{\"large_image\":\"k\",\"large_text\":\"t\"}"), tooltip);
      JsonObject url = json(builder().setLargeImageWithUrl("k", "https://example.com")).getAsJsonObject("assets");
      assertEquals(parse("{\"large_image\":\"k\",\"large_url\":\"https://example.com\"}"), url);
   }

   @Test
   void smallImageConvenienceSettersFillTheMatchingFields() {
      JsonObject tooltip = json(builder().setLargeImage("l").setSmallImageWithTooltip("k", "t"))
         .getAsJsonObject("assets");
      assertEquals("t", tooltip.get("small_text").getAsString());
      assertFalse(tooltip.has("small_url"));
      JsonObject url = json(builder().setLargeImage("l").setSmallImageWithUrl("k", "https://example.com"))
         .getAsJsonObject("assets");
      assertEquals("https://example.com", url.get("small_url").getAsString());
      assertFalse(url.has("small_text"));
      JsonObject bare = json(builder().setLargeImage("l").setSmallImage("k")).getAsJsonObject("assets");
      assertEquals("k", bare.get("small_image").getAsString());
      assertFalse(bare.has("small_text"));
      assertFalse(bare.has("small_url"));
   }

   @Test
   void laterImageCallsReplaceEarlierOnes() {
      JsonObject assets = json(builder().setLargeImage("old", "old text", "https://old.example").setLargeImage("new"))
         .getAsJsonObject("assets");
      assertEquals(parse("{\"large_image\":\"new\"}"), assets);
   }

   // --- Party ---------------------------------------------------------------------------------

   @Test
   void aPublicPartyIsSentWithIdSizeAndPrivacy() {
      JsonObject party = json(builder().setParty("p1", 2, 5, PartyPrivacy.Public)).getAsJsonObject("party");
      assertEquals(parse("{\"id\":\"p1\",\"size\":[2,5],\"privacy\":1}"), party);
   }

   @Test
   void aPrivatePartyHasPrivacyZero() {
      JsonObject party = json(builder().setParty("p1", 2, 5, PartyPrivacy.Private)).getAsJsonObject("party");
      assertEquals(0, party.get("privacy").getAsInt());
   }

   @Test
   void aMaximumSmallerThanTheSizeIsLeftOut() {
      JsonObject smaller = json(builder().setParty("p1", 3, 2, PartyPrivacy.Public)).getAsJsonObject("party");
      assertEquals(array("[3]"), smaller.get("size"));
      JsonObject missing = json(builder().setParty("p1", 3, 0, PartyPrivacy.Public)).getAsJsonObject("party");
      assertEquals(array("[3]"), missing.get("size"));
   }

   @Test
   void aMaximumEqualToTheSizeIsKept() {
      JsonObject party = json(builder().setParty("p1", 5, 5, PartyPrivacy.Public)).getAsJsonObject("party");
      assertEquals(array("[5,5]"), party.get("size"));
   }

   @Test
   void aZeroSizeSendsAnEmptySizeArray() {
      JsonObject party = json(builder().setParty("p1", 0, 4, PartyPrivacy.Public)).getAsJsonObject("party");
      assertEquals(0, party.getAsJsonArray("size").size());
   }

   @Test
   void aPartyWithoutAnIdIsNotSentEvenWhenSizesAreSet() {
      assertFalse(json(builder().setParty(null, 2, 4, PartyPrivacy.Public)).has("party"));
      assertFalse(json(builder().setParty("", 2, 4, PartyPrivacy.Public)).has("party"));
   }

   @Test
   void noPartyDetailsMeansNoPartyObject() {
      assertFalse(json(builder()).has("party"));
   }

   // --- Secrets -------------------------------------------------------------------------------

   @Test
   void eachSecretIsSentOnItsOwn() {
      assertEquals(parse("{\"join\":\"j\"}"), json(builder().setJoinSecret("j")).getAsJsonObject("secrets"));
      assertEquals(parse("{\"spectate\":\"s\"}"), json(builder().setSpectateSecret("s")).getAsJsonObject("secrets"));
      assertEquals(parse("{\"match\":\"m\"}"), json(builder().setMatchSecret("m")).getAsJsonObject("secrets"));
   }

   @Test
   void allSecretsCanBeSentTogether() {
      JsonObject secrets = json(builder().setJoinSecret("j").setSpectateSecret("s").setMatchSecret("m"))
         .getAsJsonObject("secrets");
      assertEquals(parse("{\"join\":\"j\",\"spectate\":\"s\",\"match\":\"m\"}"), secrets);
   }

   @Test
   void emptyAndNullSecretsAreLeftOut() {
      assertFalse(json(builder()).has("secrets"));
      assertFalse(json(builder().setJoinSecret("").setSpectateSecret(null).setMatchSecret("")).has("secrets"));
      JsonObject partial = json(builder().setJoinSecret("j").setSpectateSecret("")).getAsJsonObject("secrets");
      assertEquals(parse("{\"join\":\"j\"}"), partial);
   }

   // --- Buttons -------------------------------------------------------------------------------

   @Test
   void oneOrTwoButtonsAreSent() {
      assertEquals(buttons(1), json(builder().setButtons(buttons(1))).getAsJsonArray("buttons"));
      assertEquals(buttons(2), json(builder().setButtons(buttons(2))).getAsJsonArray("buttons"));
   }

   @Test
   void noButtonsOrMoreThanTwoAreDropped() {
      assertFalse(json(builder().setButtons(buttons(0))).has("buttons"));
      assertFalse(json(builder().setButtons(buttons(3))).has("buttons"));
   }

   @Test
   void aNullButtonArrayIsOmitted() {
      assertFalse(json(builder().setButtons(null)).has("buttons"));
   }

   // --- Whole-document and JSON behavior ------------------------------------------------------

   @Test
   void aFullyPopulatedPresenceProducesTheExpectedDocument() {
      JsonObject expected = parse("""
         {
            "type": 2,
            "status_display_type": 1,
            "state": "In a party",
            "state_url": "https://example.com/state",
            "details": "Ranked",
            "details_url": "https://example.com/details",
            "name": "Oxygen",
            "timestamps": {"start": 1700000000, "end": 1700003600},
            "assets": {
               "large_image": "large-key",
               "large_text": "Large text",
               "large_url": "https://example.com/large",
               "small_image": "small-key",
               "small_text": "Small text",
               "small_url": "https://example.com/small"
            },
            "party": {"id": "party-1", "size": [2, 4], "privacy": 0},
            "secrets": {"join": "join", "spectate": "spectate", "match": "match"},
            "buttons": [
               {"label": "b0", "url": "https://example.com/0"},
               {"label": "b1", "url": "https://example.com/1"}
            ],
            "instance": true
         }
         """);
      assertEquals(expected, json(full()));
   }

   @Test
   void toJsonBuildsAnEqualButFreshObjectEachCall() {
      RichPresence presence = full().build();
      JsonObject first = presence.toJson();
      JsonObject second = presence.toJson();
      assertEquals(first, second);
      assertNotSame(first, second);
   }

   @Test
   void mutatingTheReturnedJsonDoesNotAffectLaterCalls() {
      RichPresence presence = full().build();
      presence.toJson().addProperty("state", "tampered");
      assertEquals("In a party", presence.toJson().get("state").getAsString());
   }

   @Test
   void toDecodedJsonMatchesTheJsonTextForPlainContent() {
      RichPresence presence = builder().setState("Hello").setDetails("World").build();
      assertEquals(presence.toJson().toString(), presence.toDecodedJson("UTF-8"));
   }

   @Test
   void toDecodedJsonFallsBackToTheJsonTextForAnUnknownEncoding() {
      RichPresence presence = builder().setState("Hello").build();
      assertEquals(presence.toJson().toString(), presence.toDecodedJson("definitely-not-a-charset"));
   }

   // --- Equality ------------------------------------------------------------------------------

   @Test
   void identicalPresencesAreEqualWithTheSameHashCode() {
      RichPresence first = full().build();
      RichPresence second = full().build();
      assertEquals(first, second);
      assertEquals(first.hashCode(), second.hashCode());
   }

   @Test
   void aPresenceEqualsItself() {
      RichPresence presence = full().build();
      assertEquals(presence, presence);
   }

   @Test
   void aPresenceDoesNotEqualNullOrOtherTypes() {
      RichPresence presence = full().build();
      assertFalse(presence.equals(null));
      assertFalse(presence.equals("presence"));
   }

   @Test
   void buttonsAreComparedByContentNotIdentity() {
      RichPresence first = full().setButtons(buttons(2)).build();
      RichPresence second = full().setButtons(buttons(2)).build();
      assertEquals(first, second);
      assertEquals(first.hashCode(), second.hashCode());
   }

   @Test
   void changingAnySingleFieldMakesPresencesDiffer() {
      List<UnaryOperator<RichPresence.Builder>> mutations = List.of(
         b -> b.setActivityType(ActivityType.Watching),
         b -> b.setStatusDisplayType(StatusDisplayType.Details),
         b -> b.setState("other"),
         b -> b.setStateUrl("https://other.example"),
         b -> b.setDetails("other"),
         b -> b.setDetailsUrl("https://other.example"),
         b -> b.setName("other"),
         b -> b.setStartTimestamp(1L),
         b -> b.setEndTimestamp(1L),
         b -> b.setLargeImage("other", "Large text", "https://example.com/large"),
         b -> b.setLargeImage("large-key", "other", "https://example.com/large"),
         b -> b.setLargeImage("large-key", "Large text", "https://other.example"),
         b -> b.setSmallImage("other", "Small text", "https://example.com/small"),
         b -> b.setSmallImage("small-key", "other", "https://example.com/small"),
         b -> b.setSmallImage("small-key", "Small text", "https://other.example"),
         b -> b.setParty("other", 2, 4, PartyPrivacy.Private),
         b -> b.setParty("party-1", 3, 4, PartyPrivacy.Private),
         b -> b.setParty("party-1", 2, 5, PartyPrivacy.Private),
         b -> b.setParty("party-1", 2, 4, PartyPrivacy.Public),
         b -> b.setMatchSecret("other"),
         b -> b.setJoinSecret("other"),
         b -> b.setSpectateSecret("other"),
         b -> b.setButtons(buttons(1)),
         b -> b.setInstance(false)
      );
      RichPresence baseline = full().build();
      for (int index = 0; index < mutations.size(); index++) {
         RichPresence changed = mutations.get(index).apply(full()).build();
         assertNotEquals(baseline, changed, "mutation #" + index);
      }
   }

   // --- Builder -------------------------------------------------------------------------------

   @Test
   void everyBuilderSetterReturnsTheBuilderForChaining() {
      RichPresence.Builder builder = new RichPresence.Builder();
      assertSame(builder, builder.setActivityType(ActivityType.Playing));
      assertSame(builder, builder.setStatusDisplayType(StatusDisplayType.Name));
      assertSame(builder, builder.setState("s"));
      assertSame(builder, builder.setStateUrl("u"));
      assertSame(builder, builder.setDetails("d"));
      assertSame(builder, builder.setDetailsUrl("u"));
      assertSame(builder, builder.setName("n"));
      assertSame(builder, builder.setStartTimestamp(1L));
      assertSame(builder, builder.setEndTimestamp(2L));
      assertSame(builder, builder.setLargeImage("k", "t", "u"));
      assertSame(builder, builder.setLargeImageWithTooltip("k", "t"));
      assertSame(builder, builder.setLargeImageWithUrl("k", "u"));
      assertSame(builder, builder.setLargeImage("k"));
      assertSame(builder, builder.setSmallImage("k", "t", "u"));
      assertSame(builder, builder.setSmallImageWithTooltip("k", "t"));
      assertSame(builder, builder.setSmallImageWithUrl("k", "u"));
      assertSame(builder, builder.setSmallImage("k"));
      assertSame(builder, builder.setParty("p", 1, 2, PartyPrivacy.Public));
      assertSame(builder, builder.setMatchSecret("m"));
      assertSame(builder, builder.setJoinSecret("j"));
      assertSame(builder, builder.setSpectateSecret("s"));
      assertSame(builder, builder.setButtons(buttons(1)));
      assertSame(builder, builder.setInstance(true));
   }

   @Test
   void aBuiltPresenceIsNotAffectedByLaterBuilderChanges() {
      RichPresence.Builder builder = builder().setState("before");
      RichPresence built = builder.build();
      builder.setState("after");
      assertEquals("before", built.toJson().get("state").getAsString());
      assertEquals("after", builder.build().toJson().get("state").getAsString());
   }
}
