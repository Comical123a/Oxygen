package com.jagrosh.discordipc.entities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class UserTest {
   private static final long SNOWFLAKE = 175928847299117063L;

   private static User user(String nickname, String discriminator, long id, String avatar) {
      return new User("alice", nickname, discriminator, id, avatar);
   }

   @Test
   void gettersReturnTheConstructorArguments() {
      User user = new User("alice", "Alice B", "1234", 42L, "abc");
      assertEquals("alice", user.getName());
      assertEquals("Alice B", user.getNickname());
      assertEquals("1234", user.getDiscriminator());
      assertEquals(42L, user.getIdLong());
      assertEquals("abc", user.getAvatarId());
   }

   @Test
   void theIdIsAlsoAvailableAsAString() {
      assertEquals(Long.toString(SNOWFLAKE), user(null, "0", SNOWFLAKE, null).getId());
   }

   @Test
   void effectiveNamePrefersTheNickname() {
      assertEquals("Ali", user("Ali", "0", 1L, null).getEffectiveName());
   }

   @Test
   void effectiveNameFallsBackToTheUsername() {
      assertEquals("alice", user(null, "0", 1L, null).getEffectiveName());
   }

   @Test
   void anEmptyNicknameStillCountsAsANickname() {
      assertEquals("", user("", "0", 1L, null).getEffectiveName());
   }

   @Test
   void usersAreNeverBots() {
      assertFalse(user(null, "0", 1L, null).isBot());
   }

   @Test
   void mentionWrapsTheId() {
      assertEquals("<@" + SNOWFLAKE + ">", user(null, "0", SNOWFLAKE, null).getAsMention());
   }

   @Test
   void staticAvatarsAreServedAsPng() {
      User user = user(null, "0", 99L, "deadbeef");
      assertEquals("https://cdn.discordapp.com/avatars/99/deadbeef.png", user.getAvatarUrl());
   }

   @Test
   void animatedAvatarsAreServedAsGif() {
      User user = user(null, "0", 99L, "a_deadbeef");
      assertEquals("https://cdn.discordapp.com/avatars/99/a_deadbeef.gif", user.getAvatarUrl());
   }

   @Test
   void noAvatarMeansNoAvatarUrl() {
      assertNull(user(null, "0", 99L, null).getAvatarUrl());
   }

   @Test
   void effectiveAvatarUrlUsesTheCustomAvatarWhenPresent() {
      User user = user(null, "0", 99L, "deadbeef");
      assertEquals(user.getAvatarUrl(), user.getEffectiveAvatarUrl());
   }

   @Test
   void effectiveAvatarUrlFallsBackToTheDefaultAvatar() {
      User user = user(null, "0", 4194304L, null);
      assertEquals(user.getDefaultAvatarUrl(), user.getEffectiveAvatarUrl());
   }

   @Test
   void defaultAvatarUrlPointsAtTheDefaultAvatarAsset() {
      User user = user(null, "0", 4194304L, null);
      assertEquals("https://discord.com/assets/" + user.getDefaultAvatarId() + ".png", user.getDefaultAvatarUrl());
   }

   @Test
   void legacyDiscriminatorsPickTheDefaultAvatarModuloFive() {
      String[] expected = {
         "6debd47ed13483642cf09e832ed0bc1b",
         "322c936a8c8be1b803cd94861bdfa868",
         "dd4dbc0016779df1378e7812eabaa04d",
         "0e291f67c9274a1abdddeb3fd919cbaa",
         "1cbd08c76f8af6dddce02c5138971129"
      };
      for (int remainder = 0; remainder < expected.length; remainder++) {
         // Offset by 5 so the text is never "0", which selects the new username scheme.
         String discriminator = Integer.toString(5 + remainder);
         assertEquals(expected[remainder], user(null, discriminator, 1L, null).getDefaultAvatarId(), discriminator);
      }
   }

   @Test
   void legacyDiscriminatorsNeverSelectTheSixthAvatar() {
      for (int discriminator = 1; discriminator <= 9999; discriminator++) {
         String avatar = user(null, Integer.toString(discriminator), 1L, null).getDefaultAvatarId();
         assertNotEquals(User.DefaultAvatar.PINK.toString(), avatar, "discriminator " + discriminator);
      }
   }

   @Test
   void newStyleUsersPickTheDefaultAvatarFromTheIdForSmallIds() {
      // (id >> 22) % 6, valid while the id still fits in a non-negative int.
      assertEquals(User.DefaultAvatar.BLURPLE.toString(), user(null, "0", 0L, null).getDefaultAvatarId());
      assertEquals(User.DefaultAvatar.GREY.toString(), user(null, "0", 1L << 22, null).getDefaultAvatarId());
      assertEquals(User.DefaultAvatar.GREEN.toString(), user(null, "0", 2L << 22, null).getDefaultAvatarId());
      assertEquals(User.DefaultAvatar.PINK.toString(), user(null, "0", 5L << 22, null).getDefaultAvatarId());
      assertEquals(User.DefaultAvatar.BLURPLE.toString(), user(null, "0", 6L << 22, null).getDefaultAvatarId());
   }

   @Test
   void newStyleUsersPickTheDefaultAvatarFromTheFullSnowflake() {
      // Indexes computed with (id >> 22) % 6 as documented by Discord.
      assertEquals(User.DefaultAvatar.GREEN.toString(), user(null, "0", SNOWFLAKE, null).getDefaultAvatarId());
      assertEquals(User.DefaultAvatar.PINK.toString(), user(null, "0", 80351110224678912L, null).getDefaultAvatarId());
   }

   @Test
   void defaultAvatarNamesRenderAsTheirAssetHashes() {
      assertEquals("6debd47ed13483642cf09e832ed0bc1b", User.DefaultAvatar.BLURPLE.toString());
      assertEquals("1b3106e166c99cc64682", User.DefaultAvatar.PINK.toString());
      assertEquals(6, User.DefaultAvatar.values().length);
   }

   @Test
   void usersAreEqualWhenTheirIdsMatch() {
      User first = new User("alice", null, "0", 7L, null);
      User second = new User("bob", "Bobby", "1234", 7L, "avatar");
      assertEquals(first, second);
      assertEquals(first.hashCode(), second.hashCode());
   }

   @Test
   void usersWithDifferentIdsAreNotEqual() {
      assertNotEquals(user(null, "0", 7L, null), user(null, "0", 8L, null));
   }

   @Test
   void aUserIsNeverEqualToANonUser() {
      User user = user(null, "0", 7L, null);
      assertFalse(user.equals(null));
      assertFalse(user.equals("7"));
      assertTrue(user.equals(user));
   }

   @Test
   void toStringShowsTheUsernameAndId() {
      assertEquals("U:alice(7)", user("Nick", "0", 7L, null).toString());
   }
}
