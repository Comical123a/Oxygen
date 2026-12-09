package dev.oxygen.client;

import dev.oxygen.client.events.bus.EventBus;
import dev.oxygen.client.utils.inventory.ItemRegistryJsonAdapter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public interface ClientAccess {
   Logger logger = LoggerFactory.getLogger(OxygenClient.NAME);
   Minecraft oxygenMinecraft = Minecraft.getInstance();
   Gson gson = new GsonBuilder()
      .registerTypeAdapter(Item.class, new ItemRegistryJsonAdapter.ItemAdapter())
      .registerTypeAdapter(BlockItem.class, new ItemRegistryJsonAdapter.BlockItemAdapter())
      .setPrettyPrinting()
      .create();
   EventBus eventBus = new EventBus();
   ExecutorService executorService = Executors.newCachedThreadPool();

   default boolean isWorldUnavailable() {
      return ClientAccess.oxygenMinecraft.player == null
         || ClientAccess.oxygenMinecraft.level == null;
   }

   static String getVersion() {
      return OxygenClient.VERSION;
   }

   static boolean isLocalPlayer(Object candidate) {
      return ClientAccess.oxygenMinecraft.player == candidate;
   }

}
