package dev.oxygen.client;

import dev.oxygen.client.gui.screens.ClickGuiScreen;
import dev.oxygen.client.gui.screens.HudEditorScreen;
import dev.oxygen.client.integrations.baritone.BaritoneBridge;
import dev.oxygen.client.integrations.xaero.WaypointAdapter;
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
import dev.oxygen.client.managers.ShaderRegistry;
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
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.render.FeatureBoxRenderer;
import dev.oxygen.client.render.text.LanguageTable;
import dev.oxygen.client.utils.FrameTiming;
import dev.oxygen.client.utils.combat.TotemPopTracker;
import dev.oxygen.client.utils.entity.PlayerStateTracker;
import dev.oxygen.client.utils.movement.MovementSpeedTracker;
import dev.oxygen.client.utils.world.BlockBreakTracker;
import dev.oxygen.client.utils.world.MapDataCache;
import java.util.Objects;

public final class ClientContext {
   public static TickRateController tickRateController;
   public static ConfigurationManager configurationManager;
   public static RotationManager rotationManager;
   public static volatile ModuleRegistry moduleRegistry;
   public static CommandRegistry commandRegistry;
   public static FrameTiming frameTiming;
   public static ServerStateManager serverStateManager;
   public static SocialRegistry socialRegistry;
   public static WaypointRegistry waypointRegistry;
   public static HoleManager holeManager;
   public static SoundManager soundManager;
   public static MacroRegistry macroRegistry;
   public static InventoryStateManager inventoryStateManager;
   public static MovementPredictionManager movementPredictionManager;
   public static TotemPopTracker totemPopTracker;
   public static MovementSpeedTracker movementSpeedTracker;
   public static PlayerStateTracker playerStateTracker;
   public static FeatureBoxRenderer featureBoxRenderer;
   public static TickRateController.PlayerTicks playerTickController;
   public static StashRegistry stashRegistry;
   public static TaskScheduler taskScheduler;
   public static HudModuleRegistry hudModuleRegistry;
   public static WebhookManager webhookManager;
   public static WorldStateManager worldStateManager;
   public static CrystalInteractionManager crystalInteractionManager;
   public static MapDataCache mapDataCache;
   public static KitRegistry kitRegistry;
   public static AliasRegistry aliasRegistry;
   public static ChatFilterRegistry chatFilterRegistry;
   public static GlintRegistry glintRegistry;
   public static BlockBreakTracker blockBreakTracker;
   public static ShaderRegistry shaderRegistry;
   public static TradeRegistry tradeRegistry;
   public static BlockColorRegistry blockColorRegistry;
   public static AutoPresetRegistry autoPresetRegistry;
   public static InputOverrideManager inputOverrides;
   public static LanguageTable languageTable;
   public static SwingInteractionManager swingManager;
   public static BaritoneBridge baritoneBridge;
   public static WaypointAdapter waypointAdapter;
   public static ClickGuiScreen clickGui;
   private static HudEditorScreen hudEditor;

   private ClientContext() {
   }

   public static <T extends Module> T getModule(Class<T> moduleType) {
      Objects.requireNonNull(moduleType, "Module type");
      ModuleRegistry registry = moduleRegistry;
      return registry == null ? null : moduleType.cast(registry.getModule(moduleType));
   }

   public static ClickGuiScreen getClickGui() {
      if (clickGui == null) {
         clickGui = new ClickGuiScreen();
      }

      return clickGui;
   }

   public static HudEditorScreen getHudEditor() {
      if (hudEditor == null) {
         hudEditor = new HudEditorScreen();
      }

      return hudEditor;
   }
}
