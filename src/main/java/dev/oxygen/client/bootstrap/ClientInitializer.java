package dev.oxygen.client.bootstrap;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.OxygenClient;
import dev.oxygen.client.events.ClientInitializationEvent;
import dev.oxygen.client.integrations.baritone.BaritoneAdapter;
import dev.oxygen.client.integrations.baritone.DisabledBaritoneBridge;
import dev.oxygen.client.integrations.xaero.DisabledWaypointAdapter;
import dev.oxygen.client.integrations.xaero.XaeroWaypointAdapter;
import dev.oxygen.client.managers.AliasRegistry;
import dev.oxygen.client.managers.AutoPresetRegistry;
import dev.oxygen.client.managers.BlockColorRegistry;
import dev.oxygen.client.managers.ChatFilterRegistry;
import dev.oxygen.client.managers.CommandRegistry;
import dev.oxygen.client.managers.ConfigurationManager;
import dev.oxygen.client.managers.CrystalInteractionManager;
import dev.oxygen.client.managers.GlintRegistry;
import dev.oxygen.client.managers.HoleManager;
import dev.oxygen.client.managers.HudModuleRegistry;
import dev.oxygen.client.managers.InputOverrideManager;
import dev.oxygen.client.managers.InventoryStateManager;
import dev.oxygen.client.managers.KitRegistry;
import dev.oxygen.client.managers.MacroRegistry;
import dev.oxygen.client.managers.ModuleRegistry;
import dev.oxygen.client.managers.MovementPredictionManager;
import dev.oxygen.client.managers.RotationManager;
import dev.oxygen.client.managers.ServerStateManager;
import dev.oxygen.client.managers.SocialRegistry;
import dev.oxygen.client.managers.SoundManager;
import dev.oxygen.client.managers.StashRegistry;
import dev.oxygen.client.managers.SwingInteractionManager;
import dev.oxygen.client.managers.TaskScheduler;
import dev.oxygen.client.managers.TickRateController;
import dev.oxygen.client.managers.TradeRegistry;
import dev.oxygen.client.managers.WaypointRegistry;
import dev.oxygen.client.managers.WebhookManager;
import dev.oxygen.client.managers.WorldStateManager;
import dev.oxygen.client.render.FeatureBoxRenderer;
import dev.oxygen.client.render.FontSupport;
import dev.oxygen.client.render.text.LanguageTable;
import dev.oxygen.client.utils.FrameTiming;
import dev.oxygen.client.utils.combat.TotemPopTracker;
import dev.oxygen.client.utils.entity.PlayerStateTracker;
import dev.oxygen.client.utils.inventory.CustomItemRegistries;
import dev.oxygen.client.utils.movement.MovementSpeedTracker;
import dev.oxygen.client.utils.world.BlockBreakTracker;
import dev.oxygen.client.utils.world.MapDataCache;
import java.util.Locale;
import java.util.Locale.Category;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;

public final class ClientInitializer {
   private boolean managersInitialized;
   private boolean clientInitialized;

   public void initialize() {
      requireEnvironment();
      if (this.managersInitialized) {
         return;
      }
      // Constructors publish services in dependency order before modules bind to them.
      ClientContext.baritoneBridge = FabricLoader.getInstance().isModLoaded("baritone-meteor")
         ? new BaritoneAdapter() : new DisabledBaritoneBridge();
      ClientContext.waypointAdapter = FabricLoader.getInstance().isModLoaded("xaerominimap")
         ? new XaeroWaypointAdapter() : new DisabledWaypointAdapter();
      FontSupport.initialize();
      ClientContext.languageTable = new LanguageTable();
      ClientContext.inputOverrides = new InputOverrideManager();
      ClientContext.blockColorRegistry = new BlockColorRegistry();
      ClientContext.playerStateTracker = new PlayerStateTracker();
      ClientContext.serverStateManager = new ServerStateManager();
      ClientContext.blockBreakTracker = new BlockBreakTracker();
      ClientContext.tickRateController = new TickRateController();
      ClientContext.playerTickController = new TickRateController.PlayerTicks();
      ClientContext.movementPredictionManager = new MovementPredictionManager();
      ClientContext.holeManager = new HoleManager();
      ClientContext.totemPopTracker = new TotemPopTracker();
      ClientContext.movementSpeedTracker = new MovementSpeedTracker();
      ClientContext.rotationManager = new RotationManager();
      ClientContext.waypointRegistry = new WaypointRegistry();
      ClientContext.featureBoxRenderer = new FeatureBoxRenderer();
      ClientContext.taskScheduler = new TaskScheduler();
      ClientContext.moduleRegistry = new ModuleRegistry();
      ClientContext.hudModuleRegistry = new HudModuleRegistry();
      ClientContext.tradeRegistry = new TradeRegistry();
      ClientContext.commandRegistry = new CommandRegistry();
      ClientContext.frameTiming = new FrameTiming();
      ClientContext.macroRegistry = new MacroRegistry();
      ClientContext.socialRegistry = new SocialRegistry();
      ClientContext.soundManager = new SoundManager();
      ClientContext.inventoryStateManager = new InventoryStateManager();
      ClientContext.stashRegistry = new StashRegistry();
      ClientContext.webhookManager = new WebhookManager();
      ClientContext.worldStateManager = new WorldStateManager();
      ClientContext.crystalInteractionManager = new CrystalInteractionManager();
      ClientContext.mapDataCache = new MapDataCache();
      ClientContext.kitRegistry = new KitRegistry();
      ClientContext.aliasRegistry = new AliasRegistry();
      ClientContext.chatFilterRegistry = new ChatFilterRegistry();
      ClientContext.glintRegistry = new GlintRegistry();
      ClientContext.autoPresetRegistry = new AutoPresetRegistry();
      ClientContext.swingManager = new SwingInteractionManager();
      Locale.setDefault(Category.FORMAT, Locale.US);
      this.managersInitialized = true;
      OxygenClient.LOGGER.info("Oxygen main initialization completed.");
   }

   public void initializeClient() {
      requireEnvironment();
      if (!this.managersInitialized) {
         throw new IllegalStateException("Oxygen client initialization requires the main phase.");
      }
      if (this.clientInitialized) {
         return;
      }
      ModuleDependencies.bind(ClientContext.moduleRegistry);
      ClientAccess.eventBus.post(new ClientInitializationEvent());
      ClientContext.soundManager.reload();
      ClientContext.configurationManager = new ConfigurationManager();
      ConfigurationManager configuration = ClientContext.configurationManager;
      ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> CustomItemRegistries.initialize());
      configuration.load();
      this.clientInitialized = true;
      OxygenClient.LOGGER.info("Oxygen client initialization completed.");
   }

   private static void requireEnvironment() {
      FabricLoader fabric = FabricLoader.getInstance();
      if (fabric.getEnvironmentType() != EnvType.CLIENT || Runtime.version().feature() < 25) {
         throw new IllegalStateException("Oxygen requires the Fabric client environment and Java 25 or newer.");
      }
      String minecraft = fabric.getModContainer("minecraft")
         .orElseThrow(() -> new IllegalStateException("Minecraft mod container is missing."))
         .getMetadata().getVersion().getFriendlyString();
      if (!"26.3".equals(minecraft)) {
         throw new IllegalStateException("Oxygen requires Minecraft 26.3; found " + minecraft);
      }
   }
}

