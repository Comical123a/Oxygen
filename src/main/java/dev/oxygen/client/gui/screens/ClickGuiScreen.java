package dev.oxygen.client.gui.screens;

import com.mojang.blaze3d.platform.InputConstants;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.gui.ClickGuiStyle;
import dev.oxygen.client.gui.ClickGuiTheme;
import dev.oxygen.client.gui.panels.CustomCategoryPanel;
import dev.oxygen.client.gui.panels.MeteorCategoryPanel;
import dev.oxygen.client.gui.panels.Panel;
import dev.oxygen.client.gui.panels.ModuleCategoryPanel;
import dev.oxygen.client.render.GuiDrawUtils;
import dev.oxygen.client.gui.components.SettingComponent;
import dev.oxygen.client.config.ModulePresetCodec;
import dev.oxygen.client.render.TextUtils;
import dev.oxygen.client.utils.FloatAnimation;
import dev.oxygen.client.utils.ElapsedTimer;
import dev.oxygen.client.render.ColorUtils;
import dev.oxygen.client.gui.GuiElement;
import dev.oxygen.client.render.FontRenderer;
import dev.oxygen.client.gui.components.ModuleComponent;
import dev.oxygen.client.managers.ConfigurationManager;
import dev.oxygen.client.render.GuiScaleUtils;
import dev.oxygen.client.modules.HudWidgetModule;
import dev.oxygen.client.modules.Keybind;
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.modules.client.HUDModule;
import dev.oxygen.client.modules.client.UIModule;

import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

public class ClickGuiScreen extends ClientScreen implements ClientAccess {

   private static final HUDModule HUD = (HUDModule)ClientContext.getModule(HUDModule.class);
   private static final int METEOR_PANEL_START_Y = 8;
   private static final int METEOR_PANEL_GAP = 3;
   private static final int METEOR_MARGIN_X = 8;
   private static final int METEOR_BOTTOM_MARGIN = 8;
   private static final int CUSTOM_SIDEBAR_WIDTH = 92;
   private static final int CUSTOM_WINDOW_TOP = 10;
   private static final int CUSTOM_WINDOW_PADDING = 8;
   private static final int CUSTOM_SEARCH_TOP = 10;
   private static final int CUSTOM_SEARCH_HEIGHT = 18;
   private static final int CUSTOM_CONTENT_TOP = 38;
   private static final int CUSTOM_TAB_TOP = 48;
   private static final int CUSTOM_TAB_HEIGHT = 16;
   private static final int CUSTOM_TAB_SPACING = 19;
   private static final int CUSTOM_WINDOW_MIN_HEIGHT = 200;
   private final LinkedHashSet<Module> expandedModules = new LinkedHashSet<>();
   private ClickGuiStyle appliedStyle = ClickGuiStyle.DEFAULT;
   private ModuleCategory customCategory = ModuleCategory.COMBAT;
   private SettingComponent<?> editingSetting = null;
   private boolean searchCursorVisible;
   private final FloatAnimation searchFocusAnimation = new FloatAnimation();
   private final ElapsedTimer searchCursorTimer = new ElapsedTimer();
   public EditBox searchBox;
   private String searchCompletion;
   public List openModuleComponents = new ArrayList();

   private static boolean isControlDown() {
      long window = ClientAccess.oxygenMinecraft.getWindow().handle();
      return InputConstants.isKeyDown(InputConstants.KEY_LCONTROL)
         || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL);
   }

   private void handleSearchKey(int keyCode) {
      String searchText = this.searchBox.getValue();
      switch (keyCode) {
         case InputConstants.KEY_F:
            if (isControlDown()) {
               if (this.searchBox.isFocused()) {
                  this.reset();
               } else {
                  this.setInitialFocus(this.searchBox);
               }
            }
            break;
         case InputConstants.KEY_RETURN:
         case InputConstants.KEY_NUMPADENTER:
            String completedSearch = TextUtils.normalizeKeyboardLayout(
               searchText + this.searchCompletion
            );
            boolean foundModule = this.openMatchingModule(completedSearch);
            if (!foundModule && this.appliedStyle == ClickGuiStyle.CUSTOM) {
               for (Object moduleEntry : (List<?>)ClientContext.moduleRegistry.getRegistry()) {
                  Module module = (Module)moduleEntry;
                  if (module.getCategory() != ModuleCategory.HUD
                     && module.getName().equalsIgnoreCase(completedSearch)) {
                     this.setCustomCategory(module.getCategory());
                     foundModule = this.openMatchingModule(completedSearch);
                     break;
                  }
               }
            }

            this.reset();
            break;
         case InputConstants.KEY_TAB:
            if (this.searchBox.isFocused()) {
               EditBox completionBox = this.searchBox;
               String currentCompletion = this.searchCompletion;
               completionBox.setValue(TextUtils.normalizeKeyboardLayout(
                  searchText + currentCompletion
               ));
            }
            break;
         case InputConstants.KEY_BACKSPACE:
         case InputConstants.KEY_DELETE:
            if (this.searchBox.isFocused()
               && !searchText.isEmpty()) {
               this.searchBox
                  .setValue(
                     isControlDown()
                        ? ""
                        : searchText.substring(0, searchText.length() - 1)
                  );
            }
      }
   }

   private String getSearchCursor() {
      if (this.searchCursorTimer
         .hasElapsed(500L)) {
         this.searchCursorVisible = !this.searchCursorVisible;
         this.searchCursorTimer
            .reset();
      }

      return this.searchCursorVisible ? "_" : "";
   }

   private void handlePresetPaste(int keyCode) {
      if (isControlDown() && keyCode == InputConstants.KEY_V) {
         ModulePresetCodec presetCodec = ClientContext.configurationManager
            .getModulePresetCodec();

         try {
            ModulePresetCodec.DecodedPreset decodedPreset = presetCodec.decode(
               ClientAccess.oxygenMinecraft.keyboardHandler.getClipboard()
            );
            ModuleImportConfirmationScreen presetScreen = new ModuleImportConfirmationScreen(
               ClientContext.getClickGui(),
               decodedPreset.module(),
               decodedPreset.json()
            );
            presetScreen.open();
         } catch (Exception pasteException) {
            pasteException.printStackTrace();
         }
      }
   }

   public EditBox getSearchBox() {
      return this.searchBox;
   }

   public SettingComponent<?> getEditingSetting() {
      return this.editingSetting;
   }

   public ClickGuiScreen() {
      this.rebuildPanels();
   }

   private ClickGuiStyle getSelectedStyle() {
      if (UIModule.INSTANCE == null) {
         return ClickGuiStyle.DEFAULT;
      }

      return UIModule.INSTANCE.clickGuiStyleSetting.getValue();
   }

   private void rebuildPanels() {
      this.captureExpandedModules();
      this.appliedStyle = this.getSelectedStyle();
      if (this.customCategory == null || this.customCategory == ModuleCategory.HUD) {
         this.customCategory = ModuleCategory.COMBAT;
      }

      this.panels.clear();
      switch (this.appliedStyle) {
         case DEFAULT:
            for (ModuleCategory category : ModuleCategory.values()) {
               if (category != ModuleCategory.HUD) {
                  this.panels.add(new ModuleCategoryPanel(category));
               }
            }
            break;
         case METEOR:
            for (ModuleCategory category : ModuleCategory.values()) {
               if (category != ModuleCategory.HUD) {
                  this.panels.add(new MeteorCategoryPanel(category));
               }
            }
            break;
         case CUSTOM:
            this.panels.add(new CustomCategoryPanel(this.customCategory));
      }

      this.restoreExpandedModules();
   }

   public void onModuleExpansionChanged(Module module, boolean open) {
      if (open) {
         this.expandedModules.remove(module);
         this.expandedModules.add(module);
      } else {
         this.expandedModules.remove(module);
      }
   }

   private void captureExpandedModules() {
      for (Panel panel : this.panels) {
         for (Object childEntry : panel.getChildren()) {
            if (childEntry instanceof ModuleComponent component) {
               if (component.isOpen()) {
                  this.expandedModules.remove(component.getModule());
                  this.expandedModules.add(component.getModule());
               } else {
                  this.expandedModules.remove(component.getModule());
               }
            }
         }
      }
   }

   private void restoreExpandedModules() {
      this.openModuleComponents.clear();
      this.editingSetting = null;
      if (this.expandedModules.isEmpty()) {
         return;
      }

      for (Panel panel : this.panels) {
         for (Object childEntry : panel.getChildren()) {
            if (childEntry instanceof ModuleComponent component
               && this.expandedModules.contains(component.getModule())) {
               component.setOpen(true);
               this.openModuleComponents.add(component);
            }
         }
      }
   }

   private void applyStyleIfNeeded() {
      if (this.getSelectedStyle() == this.appliedStyle) {
         return;
      }

      this.rebuildPanels();
      this.guiScale = UIModule.INSTANCE.scaleSetting.getValue();
      this.layoutPanels();
      this.panels.forEach(Panel::init);
   }

   private void sortPanels() {
      this.panels.sort(
         Comparator.comparing(
            (Panel panel) -> panel.getCategory() == null
               ? 100
               : panel.getCategory().ordinal()
         )
      );
   }

   private void layoutPanels() {
      this.sortPanels();
      if (this.appliedStyle == ClickGuiStyle.CUSTOM) {
         Panel panel = this.getCustomPanel();
         if (panel != null) {
            panel.setX(this.getCustomPanelX());
            panel.setY(CUSTOM_WINDOW_TOP + CUSTOM_CONTENT_TOP);
         }
         return;
      }

      if (this.appliedStyle == ClickGuiStyle.METEOR) {
         if (this.panels.isEmpty()) {
            return;
         }

         int panelWidth = this.panels.getFirst().getWidth();
         int availableWidth = GuiScaleUtils.getScaledWidth() - METEOR_MARGIN_X * 2;
         int columns = Math.max(
            1,
            (availableWidth + METEOR_PANEL_GAP) / (panelWidth + METEOR_PANEL_GAP)
         );
         columns = Math.min(columns, this.panels.size());
         int rows = (this.panels.size() + columns - 1) / columns;
         int availableHeight = GuiScaleUtils.getScaledHeight()
            - METEOR_PANEL_START_Y
            - METEOR_BOTTOM_MARGIN;
         int rowHeight = Math.max(
            36,
            (availableHeight - (rows - 1) * METEOR_PANEL_GAP) / Math.max(1, rows)
         );
         int gridWidth = columns * panelWidth + (columns - 1) * METEOR_PANEL_GAP;
         int startX = Math.max(
            METEOR_MARGIN_X,
            (GuiScaleUtils.getScaledWidth() - gridWidth) / 2
         );
         for (int index = 0; index < this.panels.size(); index++) {
            Panel panel = this.panels.get(index);
            int row = index / columns;
            int column = index % columns;
            panel.setX(startX + column * (panelWidth + METEOR_PANEL_GAP));
            panel.setY(METEOR_PANEL_START_Y + row * (rowHeight + METEOR_PANEL_GAP));
            if (panel instanceof MeteorCategoryPanel meteorPanel) {
               meteorPanel.setHeightLimit(rowHeight);
            }
         }
         return;
      }

      int panelX = 10;
      for (Panel panel : this.panels) {
         panel.setX(panelX);
         panel.setY(5);
         panelX += panel.getWidth() + 3;
      }
   }

   private Panel getCustomPanel() {
      for (Panel panel : this.panels) {
         if (panel.getClickGuiStyle() == ClickGuiStyle.CUSTOM) {
            return panel;
         }
      }

      return this.panels.isEmpty() ? null : this.panels.getFirst();
   }

   private int getCustomPanelWidth() {
      Panel panel = this.getCustomPanel();
      return panel == null ? 168 : panel.getWidth();
   }

   private int getCustomWindowWidth() {
      return CUSTOM_SIDEBAR_WIDTH + CUSTOM_WINDOW_PADDING * 2 + this.getCustomPanelWidth();
   }

   private int getCustomWindowX() {
      return Math.max(
         8,
         (GuiScaleUtils.getScaledWidth() - this.getCustomWindowWidth()) / 2
      );
   }

   private int getCustomPanelX() {
      return this.getCustomWindowX() + CUSTOM_SIDEBAR_WIDTH + CUSTOM_WINDOW_PADDING;
   }

   private int getCustomWindowBottom() {
      Panel panel = this.getCustomPanel();
      int panelBottom = panel == null
         ? CUSTOM_WINDOW_TOP + CUSTOM_WINDOW_MIN_HEIGHT
         : panel.getY() + panel.getHeight() + CUSTOM_WINDOW_PADDING;
      int minimumBottom = CUSTOM_WINDOW_TOP + CUSTOM_WINDOW_MIN_HEIGHT;
      return Math.min(
         GuiScaleUtils.getScaledHeight() - 8,
         Math.max(minimumBottom, panelBottom)
      );
   }

   private int getCustomTabY(int index) {
      return CUSTOM_WINDOW_TOP + CUSTOM_TAB_TOP + index * CUSTOM_TAB_SPACING;
   }

   private void setCustomCategory(ModuleCategory category) {
      if (category == null || category == ModuleCategory.HUD || category == this.customCategory) {
         return;
      }

      this.customCategory = category;
      this.rebuildPanels();
      this.guiScale = UIModule.INSTANCE.scaleSetting.getValue();
      this.layoutPanels();
      this.panels.forEach(Panel::init);
   }

   private ModuleCategory getCustomCategoryAt(double mouseX, double mouseY) {
      int windowX = this.getCustomWindowX();
      int tabIndex = 0;
      for (ModuleCategory category : ModuleCategory.values()) {
         if (category == ModuleCategory.HUD) {
            continue;
         }

         int tabY = this.getCustomTabY(tabIndex);
         if (mouseX >= windowX + 8
            && mouseX <= windowX + CUSTOM_SIDEBAR_WIDTH - 8
            && mouseY >= tabY
            && mouseY <= tabY + CUSTOM_TAB_HEIGHT) {
            return category;
         }

         tabIndex++;
      }

      return null;
   }

   private boolean isCustomSearchHovered(double mouseX, double mouseY) {
      int searchX = this.getCustomPanelX();
      int searchY = CUSTOM_WINDOW_TOP + CUSTOM_SEARCH_TOP;
      return mouseX >= searchX
         && mouseX <= searchX + this.getCustomPanelWidth()
         && mouseY >= searchY
         && mouseY <= searchY + CUSTOM_SEARCH_HEIGHT;
   }

   private boolean isModuleSearchMatch(Module module, String searchText) {
      if (module instanceof HUDModule || module instanceof HudWidgetModule) {
         return false;
      }

      if (module.getName().toLowerCase(Locale.ROOT).startsWith(searchText)) {
         return true;
      }

      for (String alias : module.getAliases()) {
         if (TextUtils.containsIgnoreCase(alias, searchText)) {
            return true;
         }
      }

      return false;
   }

   private boolean customPanelHasSearchMatch(String searchText) {
      Panel panel = this.getCustomPanel();
      if (panel == null) {
         return false;
      }

      for (Object childEntry : panel.getChildren()) {
         GuiElement child = (GuiElement)childEntry;
         if (child instanceof ModuleComponent moduleComponent
            && this.isModuleSearchMatch(moduleComponent.getModule(), searchText)) {
            return true;
         }
      }

      return false;
   }

   private boolean openMatchingModule(String completedSearch) {
      for (Panel panel : this.panels) {
         for (Object childEntry : panel.getChildren()) {
            GuiElement element = (GuiElement)childEntry;
            if (element instanceof ModuleComponent moduleComponent
               && moduleComponent.getModule().getName().equalsIgnoreCase(completedSearch)) {
               moduleComponent.setOpen(true);
               moduleComponent.startSearchHighlight();
               return true;
            }
         }
      }

      return false;
   }

   private void syncCustomCategoryToSearch() {
      if (this.appliedStyle != ClickGuiStyle.CUSTOM || this.searchBox == null) {
         return;
      }

      String rawSearch = this.searchBox.getValue();
      if (rawSearch.isBlank()) {
         return;
      }

      String searchText = TextUtils.normalizeKeyboardLayout(rawSearch.toLowerCase(Locale.ROOT));
      if (this.customPanelHasSearchMatch(searchText)) {
         return;
      }

      for (Object moduleEntry : (List<?>)ClientContext.moduleRegistry.getRegistry()) {
         Module module = (Module)moduleEntry;
         if (this.isModuleSearchMatch(module, searchText)) {
            this.setCustomCategory(module.getCategory());
            return;
         }
      }
   }

   private void renderCustomSearch(PoseStack poseStack) {
      FontRenderer fontRenderer = FontRenderer.INSTANCE;
      int fontHeight = fontRenderer.getHeight();
      float searchX = this.getCustomPanelX() + 7.0F;
      float searchY = CUSTOM_WINDOW_TOP
         + CUSTOM_SEARCH_TOP
         + (CUSTOM_SEARCH_HEIGHT - fontHeight) / 2.0F
         + 0.5F;
      String searchText = this.searchBox.getValue();
      if (this.searchBox.isFocused()) {
         String searchLabel = searchText
            + ChatFormatting.GRAY
            + this.searchCompletion
            + ChatFormatting.WHITE
            + this.getSearchCursor();
         fontRenderer.drawWithShadow(poseStack, searchLabel, searchX, searchY, Color.white);
      } else if (searchText.isEmpty()) {
         fontRenderer.drawWithShadow(
            poseStack, "Search...", searchX, searchY, ClickGuiTheme.CUSTOM_TEXT
         );
      } else {
         fontRenderer.drawWithShadow(poseStack, searchText, searchX, searchY, Color.white);
      }
   }

   private void renderCustomSidebar(PoseStack poseStack, int mouseX, int mouseY) {
      FontRenderer fontRenderer = FontRenderer.INSTANCE;
      int windowX = this.getCustomWindowX();
      Color accentColor = ClickGuiTheme.customAccent();
      int fontHeight = fontRenderer.getHeight();
      fontRenderer.drawWithShadow(
         poseStack, "OXYGEN", windowX + 12, CUSTOM_WINDOW_TOP + 12, accentColor
      );
      fontRenderer.drawWithShadow(
         poseStack, "CUSTOM UI", windowX + 12, CUSTOM_WINDOW_TOP + 25, ClickGuiTheme.CUSTOM_TEXT
      );
      int tabIndex = 0;
      for (ModuleCategory category : ModuleCategory.values()) {
         if (category == ModuleCategory.HUD) {
            continue;
         }

         int tabY = this.getCustomTabY(tabIndex);
         boolean selected = category == this.customCategory;
         boolean hovered = mouseX >= windowX + 8
            && mouseX <= windowX + CUSTOM_SIDEBAR_WIDTH - 8
            && mouseY >= tabY
            && mouseY <= tabY + CUSTOM_TAB_HEIGHT;
         if (selected) {
            GuiDrawUtils.fillRect(
               poseStack,
               windowX + 8,
               tabY,
               windowX + CUSTOM_SIDEBAR_WIDTH - 8,
               tabY + CUSTOM_TAB_HEIGHT,
               ColorUtils.withAlpha(accentColor, 0.16F)
            );
            GuiDrawUtils.fillRect(
               poseStack,
               windowX + 8,
               tabY,
               windowX + 10,
               tabY + CUSTOM_TAB_HEIGHT,
               accentColor
            );
         } else if (hovered) {
            GuiDrawUtils.fillRect(
               poseStack,
               windowX + 8,
               tabY,
               windowX + CUSTOM_SIDEBAR_WIDTH - 8,
               tabY + CUSTOM_TAB_HEIGHT,
               ColorUtils.withAlpha(Color.white, 0.045F)
            );
         }

         GuiDrawUtils.fillRect(
            poseStack,
            windowX + 16,
            tabY + 6,
            windowX + 20,
            tabY + 10,
            ClickGuiTheme.meteorCategory(category)
         );
         fontRenderer.drawWithShadow(
            poseStack,
            FontRenderer.capitalize(category.getName()),
            windowX + 25,
            tabY + (CUSTOM_TAB_HEIGHT - fontHeight) / 2.0F + 0.5F,
            selected ? Color.white : ClickGuiTheme.CUSTOM_TEXT
         );
         tabIndex++;
      }
   }

   private void renderCustomWindowBackground(PoseStack poseStack) {
      int windowX = this.getCustomWindowX();
      int windowWidth = this.getCustomWindowWidth();
      int windowBottom = this.getCustomWindowBottom();
      int panelX = this.getCustomPanelX();
      Color accentColor = ClickGuiTheme.customAccent();
      GuiDrawUtils.fillRect(
         poseStack,
         windowX + 4,
         CUSTOM_WINDOW_TOP + 5,
         windowX + windowWidth + 4,
         windowBottom + 5,
         new Color(0, 0, 0, 90)
      );
      GuiDrawUtils.fillRect(
         poseStack,
         windowX,
         CUSTOM_WINDOW_TOP,
         windowX + windowWidth,
         windowBottom,
         ClickGuiTheme.CUSTOM_BODY
      );
      GuiDrawUtils.fillRect(
         poseStack,
         windowX,
         CUSTOM_WINDOW_TOP,
         windowX + CUSTOM_SIDEBAR_WIDTH,
         windowBottom,
         ClickGuiTheme.CUSTOM_SIDEBAR
      );
      GuiDrawUtils.fillRect(
         poseStack,
         windowX + CUSTOM_SIDEBAR_WIDTH,
         CUSTOM_WINDOW_TOP,
         windowX + CUSTOM_SIDEBAR_WIDTH + 1,
         windowBottom,
         ClickGuiTheme.CUSTOM_BORDER
      );
      GuiDrawUtils.fillRect(
         poseStack,
         windowX,
         CUSTOM_WINDOW_TOP,
         windowX + windowWidth,
         CUSTOM_WINDOW_TOP + 2,
         accentColor
      );
      GuiDrawUtils.fillRect(
         poseStack,
         panelX,
         CUSTOM_WINDOW_TOP + CUSTOM_SEARCH_TOP,
         panelX + this.getCustomPanelWidth(),
         CUSTOM_WINDOW_TOP + CUSTOM_SEARCH_TOP + CUSTOM_SEARCH_HEIGHT,
         ClickGuiTheme.CUSTOM_SEARCH
      );
      GuiDrawUtils.fillRect(
         poseStack,
         panelX,
         CUSTOM_WINDOW_TOP + CUSTOM_SEARCH_TOP + CUSTOM_SEARCH_HEIGHT - 1,
         panelX + this.getCustomPanelWidth(),
         CUSTOM_WINDOW_TOP + CUSTOM_SEARCH_TOP + CUSTOM_SEARCH_HEIGHT,
         ColorUtils.withAlpha(accentColor, 0.55F)
      );
      GuiDrawUtils.flush(false);
   }

   private void renderMeteorBackground(PoseStack poseStack) {
      GuiDrawUtils.fillVerticalGradient(
         poseStack,
         0.0F,
         0.0F,
         GuiScaleUtils.getScaledWidth(),
         GuiScaleUtils.getScaledHeight(),
         new Color(4, 4, 6, 210).hashCode(),
         new Color(18, 18, 24, 210).hashCode()
      );
      GuiDrawUtils.flush(false);
   }

   @Override
   public void renderBackgroundOverlay(PoseStack poseStack) {
      switch (this.appliedStyle) {
         case DEFAULT -> super.renderBackgroundOverlay(poseStack);
         case METEOR -> this.renderMeteorBackground(poseStack);
         case CUSTOM -> {
            this.renderMeteorBackground(poseStack);
            this.renderCustomWindowBackground(poseStack);
         }
      }
   }

   @Override
   public void renderAeroPanels(PoseStack poseStack) {
      if (this.appliedStyle == ClickGuiStyle.DEFAULT) {
         super.renderAeroPanels(poseStack);
      }
   }

   @Override
   public void resetPanelPositions() {
      this.resetSeasonalParticles();
      this.layoutPanels();
   }

   @Override
   public void onMouseClick(double mouseX, double mouseY, int button) {
      if (this.appliedStyle != ClickGuiStyle.CUSTOM
         || button != InputConstants.MOUSE_BUTTON_LEFT) {
         return;
      }

      if (this.isCustomSearchHovered(mouseX, mouseY)) {
         this.setInitialFocus(this.searchBox);
         this.searchBox.setFocused(true);
         return;
      }

      ModuleCategory category = this.getCustomCategoryAt(mouseX, mouseY);
      if (category != null) {
         this.setCustomCategory(category);
      } else if (this.searchBox.isFocused()) {
         this.setFocused(null);
         this.searchBox.setFocused(false);
      }
   }

   @Override
   protected void reset() {
      super.reset();
      this.setFocused(null);
      this.searchBox.setFocused(false);
      this.searchBox.setValue("");
      this.searchBox.setSuggestion("");
   }

   @Override
   public void onFilesDrop(List paths) {
      PresetImportScreen.openForDroppedFiles(this, paths);
   }

   public void setEditingSetting(SettingComponent<?> component) {
      if (this.editingSetting != component && this.editingSetting != null) {
         this.editingSetting.editing = false;
         ClientAccess.oxygenMinecraft.textInputManager().stopTextInput(this.editingSetting);
      }

      this.editingSetting = component;
      if (component == null) {
         return;
      }

      // 26.3 only delivers CharacterEvent/textInput while SDL text input is active. Custom
      // setting fields are not vanilla EditBoxes, so clicking one must take ownership itself.
      if (this.searchBox != null && this.searchBox.isFocused()) {
         this.setFocused(null);
         this.searchBox.setFocused(false);
      }

      ClientAccess.oxygenMinecraft.textInputManager().startTextInput(component);
   }

   @Override
   public void renderContents(
      GuiGraphicsExtractor graphics, PoseStack poseStack, int mouseX, int mouseY, float partialTick
   ) {
      this.applyStyleIfNeeded();
      this.syncCustomCategoryToSearch();
      this.searchFocusAnimation
         .setTarget(
            this.searchBox.isFocused(), 300L
         );
      this.drawSearchDimmer(poseStack);
      int fontHeight = FontRenderer.INSTANCE
         .getHeight();
      if (this.openModuleComponents.size()
         >= (3)) {
         ((ModuleComponent)this.openModuleComponents.getFirst())
            .setOpen(
               false
            );
      }

      this.openModuleComponents.removeIf((java.util.function.Predicate<dev.oxygen.client.gui.components.ModuleComponent>)ModuleComponent::isClosed);
      if (this.appliedStyle == ClickGuiStyle.CUSTOM) {
         this.renderCustomSearch(poseStack);
         this.renderCustomSidebar(poseStack, mouseX, mouseY);
      } else if (this.searchBox.isFocused()) {
         FontRenderer fontRenderer = FontRenderer.INSTANCE;
         String searchText = this.searchBox.getValue();
         String completionText = this.searchCompletion;
         float searchTextWidth = fontRenderer.getWidth(searchText + completionText + "_");
         completionText = this.searchBox.getValue();
         String completionFormatting = String.valueOf(ChatFormatting.GRAY);
         String completionSuffix = this.searchCompletion;
         String cursor = this.getSearchCursor();
         String cursorFormatting = String.valueOf(ChatFormatting.WHITE);
         String searchLabel = completionText + completionFormatting + completionSuffix
            + cursorFormatting + cursor;
         fontRenderer.drawWithShadow(
            poseStack,
            searchLabel,
            GuiScaleUtils.getScaledWidth()
                  / 2.0F
               - searchTextWidth
                  / 2.0F,
            GuiScaleUtils.getScaledHeight()
                  / 2.0F
               - fontHeight
                  / 2.0F,
            Color.white
         );
      } else {
         String searchHint = ClientContext.languageTable
            .getTranslationOrDefault("ui.Search", "Ctrl + F to activate search");
         float hintY = GuiScaleUtils.getScaledHeight()
            - fontHeight
            - 1;
         if (this.getParentScreen() instanceof TitleScreen) {
            hintY -= fontHeight + 1;
         }

         Color hintColor = ColorUtils.pulse(
            Color.GRAY, Color.WHITE, 2000.0D, 250.0D
         );
         int hudMargin = HUD.getSafeX();
         FontRenderer.INSTANCE
            .drawWithShadow(
               poseStack,
               searchHint,
               GuiScaleUtils.getScaledWidth()
                  - FontRenderer.INSTANCE
                     .getWidth(searchHint)
                  - hudMargin,
               hintY - 1.0F,
               hintColor
            );
      }
   }

   private void drawSearchDimmer(PoseStack poseStack) {
      float dimmerOpacity = this.searchFocusAnimation
            .getValue()
         * 0.2F;
      int dimmerColor = ARGB.color(dimmerOpacity, 0);
      GuiDrawUtils.fillRect(
         poseStack,
         0.0F,
         0.0F,
         ClientAccess.oxygenMinecraft.getWindow().getGuiScaledWidth(),
         ClientAccess.oxygenMinecraft.getWindow().getGuiScaledHeight(),
         dimmerColor
      );
   }

   @Override
   public void init() {
      this.applyStyleIfNeeded();
      this.guiScale = UIModule.INSTANCE.scaleSetting.getValue();
      this.layoutPanels();
      super.init();
      this.searchCompletion = "";
      this.searchBox = new EditBox(
         ClientAccess.oxygenMinecraft.font,
         7,
         -100,
         100,
         9,
         Component.literal("Search")
      );
      this.searchBox.setVisible(true);
      this.searchBox.setEditable(true);
      this.searchBox
         .setMaxLength(64);
      this.searchBox
         .setResponder(
            searchText -> {
               if (!searchText.isEmpty()) {
                  for (Object moduleEntry : (List)ClientContext.moduleRegistry
                     .getRegistry()) {
                     Module module = (Module)moduleEntry;
                     if (!(module instanceof HUDModule)
                        && !(module instanceof HudWidgetModule)
                        && module.getName().toLowerCase(Locale.ROOT).startsWith(TextUtils.normalizeKeyboardLayout(searchText.toLowerCase(Locale.ROOT)))) {
                        this.searchCompletion = module.getName()
                           .substring(this.searchBox.getCursorPosition());
                        return;
                     }
                  }
               }

               this.searchCompletion = "";
            }
         );
      this.addRenderableWidget(this.searchBox);
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      boolean editingSetting = this.editingSetting != null;
      super.keyPressed(event);
      if (editingSetting) {
         return true;
      }

      Keybind toggleKeybind = UIModule.INSTANCE.getKeybind();
      if (toggleKeybind.code()
            == event.key()
         && !toggleKeybind.mouse()
         && this.escapeCloseAllowed
         && !this.searchBox.isFocused()) {
         this.closeWithTransition();
         return true;
      } else {
         this.handleSearchKey(event.key());
         this.handlePresetPaste(event.key());
         return true;
      }
   }

   @Override
   public void closeWithTransition() {
      super.closeWithTransition();
      ClientAccess.executorService.submit(
         () -> ClientContext.configurationManager
            .save()
      );
   }

}
