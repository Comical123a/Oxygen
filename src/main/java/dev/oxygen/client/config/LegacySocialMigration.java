package dev.oxygen.client.config;

import dev.oxygen.client.managers.ConfigurationManager;
import dev.oxygen.client.managers.SocialRegistry;
import dev.oxygen.client.utils.FileUtils;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Iterator;

public final class LegacySocialMigration implements ClientAccess {
   private LegacySocialMigration() {
   }

   public static void migrate() throws IOException {
      Path friendsPath = ConfigurationManager.ROOT_DIRECTORY.resolve("friends.json");
      Path socialsPath = ConfigurationManager.ROOT_DIRECTORY.resolve("socials.json");
      if (!friendsPath.toFile().exists()) {
         return;
      }
      if (socialsPath.toFile().exists()) {
         return;
      }

      String friendsText = FileUtils.readUtf8(friendsPath);
      JsonObject friendsRoot = JsonParser.parseString(friendsText).getAsJsonObject();
      JsonArray friends = friendsRoot.getAsJsonArray("friends");
      Iterator<JsonElement> friendIterator = friends.iterator();
      while (friendIterator.hasNext()) {
         JsonElement friend = friendIterator.next();
         SocialRegistry registry = ClientContext.socialRegistry;
         String name = friend.getAsString();
         registry.addFriend(name);
      }

      Gson gson = ClientAccess.gson;
      SocialRegistry registry = ClientContext.socialRegistry;
      JsonElement socials = registry.toJson();
      FileUtils.writeUtf8(socialsPath, gson.toJson(socials));
      friendsPath.toFile().delete();
   }
}
