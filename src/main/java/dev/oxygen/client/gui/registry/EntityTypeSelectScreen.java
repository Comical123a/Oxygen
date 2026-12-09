package dev.oxygen.client.gui.registry;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.gui.CursorType;
import dev.oxygen.client.gui.ScissorStack;
import dev.oxygen.client.gui.screens.ClientScreen;
import dev.oxygen.client.modules.client.UIModule;
import dev.oxygen.client.render.FontRenderer;
import dev.oxygen.client.render.GuiDrawUtils;
import dev.oxygen.client.render.GuiScaleUtils;
import dev.oxygen.client.settings.RegistrySetSetting;
import dev.oxygen.client.utils.ElapsedTimer;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

/**
 * Searchable entity picker modelled after the classic "Select entities" window.
 *
 * <p>Vanilla only exposes entity rendering through the deferred GUI render state, which Oxygen's
 * immediate-mode screens draw after the GUI renderer has already run. Entity rows therefore use
 * spawn egg item icons (with a drawn fallback for entities that have no egg), keeping the icons
 * consistent with the rest of the click GUI.
 */
public class EntityTypeSelectScreen extends ClientScreen {
   private static final int WINDOW_MAX_WIDTH = 300;
   private static final int WINDOW_MIN_WIDTH = 220;
   private static final int WINDOW_MAX_HEIGHT = 280;
   private static final int WINDOW_PADDING = 8;
   private static final int SCROLLBAR_WIDTH = 5;
   private static final int SECTION_GAP = 3;
   private static final int ICON_SIZE = 16;
   private static final int MAX_SEARCH_LENGTH = 64;
   private static final CategoryDefinition[] CATEGORY_DEFINITIONS = new CategoryDefinition[]{
      new CategoryDefinition("Animals", MobCategory.CREATURE),
      new CategoryDefinition(
         "Water Animals",
         MobCategory.WATER_AMBIENT,
         MobCategory.WATER_CREATURE,
         MobCategory.UNDERGROUND_WATER_CREATURE,
         MobCategory.AXOLOTLS
      ),
      new CategoryDefinition("Monsters", MobCategory.MONSTER),
      new CategoryDefinition("Ambient", MobCategory.AMBIENT),
      new CategoryDefinition("Misc", MobCategory.MISC)
   };

   private final RegistrySetSetting<EntityType<?>> registrySetting;
   private final Screen parentScreen;
   private final List<Category> categories = new ArrayList<>();
   private final List<Row> rows = new ArrayList<>();
   private final Map<EntityType<?>, String> displayNames = new HashMap<>();
   private final Map<EntityType<?>, String> searchKeys = new HashMap<>();
   private final Map<EntityType<?>, ItemStack> icons = new HashMap<>();
   private final Set<String> expandedSections = new HashSet<>();
   private final ElapsedTimer cursorTimer = new ElapsedTimer();

   private String searchText = "";
   private int searchCursor;
   private boolean searchFocused = true;
   private boolean cursorVisible = true;
   private int scrollOffset;
   private boolean windowExpanded = true;
   private boolean draggingScrollbar;
   private int scrollbarDragOffset;

   private int windowX;
   private int windowY;
   private int windowWidth;
   private int windowHeight;
   private int headerHeight;
   private int innerX;
   private int innerWidth;
   private int searchY;
   private int searchHeight;
   private int listTop;
   private int listBottom;
   private int listHeight;
   private int contentX;
   private int contentWidth;
   private int scrollbarX;
   private int scrollbarThumbY;
   private int scrollbarThumbHeight;
   private int scrollbarTrackHeight;
   private int maxScrollOffset;
   private int contentHeight;
   private int categoryHeight;
   private int rowHeight;
   private int checkboxSize;
   private int fontHeight;

   public EntityTypeSelectScreen(Screen parentScreen, RegistrySetSetting<EntityType<?>> registrySetting) {
      this.parentScreen = parentScreen;
      this.registrySetting = registrySetting;
      this.expandedSections.add("Animals");
      this.rebuildCategories();
   }

   @Override
   protected void init() {
      super.init();
      if (this.searchFocused) {
         ClientAccess.oxygenMinecraft.textInputManager().startTextInput(this);
      }
   }

   @Override
   public void onClose() {
      ClientAccess.oxygenMinecraft.textInputManager().stopTextInput(this);
      super.onClose();
   }

   @Override
   public void closeWithTransition() {
      ClientAccess.oxygenMinecraft.textInputManager().stopTextInput(this);
      if (this.parentScreen instanceof ClientScreen parentClientScreen) {
         parentClientScreen.open();
      } else {
         ClientAccess.oxygenMinecraft.gui.setScreen(this.parentScreen);
      }
   }

   @Override
   public void renderContents(
      net.minecraft.client.gui.GuiGraphicsExtractor graphics,
      PoseStack poseStack,
      int mouseX,
      int mouseY,
      float partialTick
   ) {
      this.updateLayout();
      this.updateCursorBlink();
      this.renderWindow(poseStack, mouseX, mouseY);
      if (this.windowExpanded) {
         this.renderScrollbar(poseStack, mouseX, mouseY);
      }

      this.updateCursor(mouseX, mouseY);
   }

   @Override
   public void onMouseClick(double mouseX, double mouseY, int button) {
      if (!this.isInside(mouseX, mouseY, this.windowX, this.windowY, this.windowWidth, this.windowHeight)) {
         this.setSearchFocused(false);
         return;
      }

      if (this.isInside(mouseX, mouseY, this.windowX, this.windowY, this.windowWidth, this.headerHeight)) {
         if (button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT) {
            this.windowExpanded = !this.windowExpanded;
         }

         return;
      }

      if (!this.windowExpanded) {
         return;
      }

      if (this.isInside(mouseX, mouseY, this.innerX, this.searchY, this.innerWidth, this.searchHeight)) {
         if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            this.setSearchFocused(true);
            this.searchCursor = this.cursorIndexAt(mouseX);
            this.resetCursorBlink();
         }

         return;
      }

      if (this.maxScrollOffset > 0
         && button == InputConstants.MOUSE_BUTTON_LEFT
         && this.isInside(mouseX, mouseY, this.scrollbarX, this.listTop, SCROLLBAR_WIDTH, this.listHeight)) {
         this.beginScrollbarDrag(mouseY);
         return;
      }

      this.setSearchFocused(false);

      for (Row row : this.rows) {
         if (!this.isInside(mouseX, mouseY, this.contentX, row.y, this.contentWidth, row.height)) {
            continue;
         }

         if (row.category != null) {
            float checkboxX = this.categoryCheckboxX();
            boolean overCheckbox = this.isInside(
               mouseX, mouseY, checkboxX - 2.0F, row.y, this.checkboxSize + 4.0F, row.height
            );
            if (overCheckbox
               && (button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT)) {
               this.toggleCategory(row.category);
            } else if (button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT) {
               this.toggleSection(row.category);
            }
         } else if (row.entity != null
            && (button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT)) {
            this.toggleEntity(row.entity);
         }

         return;
      }
   }

   @Override
   public void onMouseRelease(double mouseX, double mouseY, int button) {
      this.draggingScrollbar = false;
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
      if (this.draggingScrollbar) {
         double scale = GuiScaleUtils.calculateScaleMultiplier(this.guiScale);
         this.updateScrollFromThumb(event.y() / scale);
         return true;
      }

      return super.mouseDragged(event, dragX, dragY);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      double scale = GuiScaleUtils.calculateScaleMultiplier(this.guiScale);
      double x = mouseX / scale;
      double y = mouseY / scale;
      if (this.windowExpanded
         && this.maxScrollOffset > 0
         && this.isInside(x, y, this.windowX, this.windowY, this.windowWidth, this.windowHeight)) {
         int step = Math.max(1, (int)(this.rowHeight * 1.5F));
         this.scrollOffset = Mth.clamp(
            this.scrollOffset - (int)(verticalAmount * step), 0, this.maxScrollOffset
         );
         return true;
      }

      return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      int key = event.key();
      if (key == InputConstants.KEY_ESCAPE) {
         if (this.searchFocused && !this.searchText.isEmpty()) {
            this.searchText = "";
            this.searchCursor = 0;
            this.applySearchFilter();
            this.resetCursorBlink();
            return true;
         }

         this.closeWithTransition();
         return true;
      }

      if (key == InputConstants.KEY_F && event.hasControlDown()) {
         this.windowExpanded = true;
         this.setSearchFocused(true);
         return true;
      }

      if (!this.searchFocused) {
         return super.keyPressed(event);
      }

      switch (key) {
         case InputConstants.KEY_BACKSPACE:
            if (this.searchCursor > 0 && !this.searchText.isEmpty()) {
               this.searchText = new StringBuilder(this.searchText)
                  .deleteCharAt(this.searchCursor - 1)
                  .toString();
               this.searchCursor--;
               this.searchChanged();
            }
            return true;
         case InputConstants.KEY_DELETE:
            if (this.searchCursor < this.searchText.length()) {
               this.searchText = new StringBuilder(this.searchText)
                  .deleteCharAt(this.searchCursor)
                  .toString();
               this.searchChanged();
            }
            return true;
         case InputConstants.KEY_LEFT:
            this.searchCursor = Math.max(0, this.searchCursor - 1);
            this.resetCursorBlink();
            return true;
         case InputConstants.KEY_RIGHT:
            this.searchCursor = Math.min(this.searchText.length(), this.searchCursor + 1);
            this.resetCursorBlink();
            return true;
         case InputConstants.KEY_HOME:
            this.searchCursor = 0;
            this.resetCursorBlink();
            return true;
         case InputConstants.KEY_END:
            this.searchCursor = this.searchText.length();
            this.resetCursorBlink();
            return true;
         case InputConstants.KEY_RETURN:
            this.setSearchFocused(false);
            return true;
         case InputConstants.KEY_V:
            if (event.hasControlDown()) {
               String clipboard = ClientAccess.oxygenMinecraft.keyboardHandler.getClipboard();
               if (clipboard != null) {
                  this.insertSearchText(clipboard.replace('\n', ' ').replace('\r', ' '));
               }
            }
            return true;
         default:
            return super.keyPressed(event);
      }
   }

   @Override
   public boolean charTyped(CharacterEvent event) {
      if (!this.searchFocused || !this.windowExpanded) {
         return super.charTyped(event);
      }

      int codepoint = event.codepoint();
      if (codepoint < 32 || codepoint == 127) {
         return false;
      }

      String characters = event.codepointAsString();
      if (characters.isEmpty()) {
         return false;
      }

      this.insertSearchText(characters);
      return true;
   }

   private void insertSearchText(String text) {
      if (this.searchText.length() >= MAX_SEARCH_LENGTH) {
         return;
      }

      int remaining = MAX_SEARCH_LENGTH - this.searchText.length();
      if (text.length() > remaining) {
         text = text.substring(0, remaining);
      }

      this.searchCursor = Mth.clamp(this.searchCursor, 0, this.searchText.length());
      this.searchText = new StringBuilder(this.searchText)
         .insert(this.searchCursor, text)
         .toString();
      this.searchCursor += text.length();
      this.searchChanged();
   }

   private void searchChanged() {
      this.searchCursor = Mth.clamp(this.searchCursor, 0, this.searchText.length());
      this.applySearchFilter();
      this.resetCursorBlink();
   }

   private void resetCursorBlink() {
      this.cursorVisible = true;
      this.cursorTimer.reset();
   }

   private void updateCursorBlink() {
      if (this.cursorTimer.hasElapsedAndReset(500L)) {
         this.cursorVisible = !this.cursorVisible;
      }
   }

   private void setSearchFocused(boolean focused) {
      if (this.searchFocused == focused) {
         return;
      }

      this.searchFocused = focused;
      if (focused) {
         ClientAccess.oxygenMinecraft.textInputManager().startTextInput(this);
         this.resetCursorBlink();
      } else {
         ClientAccess.oxygenMinecraft.textInputManager().stopTextInput(this);
      }
   }

   private void rebuildCategories() {
      this.categories.clear();
      this.displayNames.clear();
      this.searchKeys.clear();
      this.icons.clear();
      EnumMap<MobCategory, Category> categoriesByType = new EnumMap<>(MobCategory.class);

      for (CategoryDefinition definition : CATEGORY_DEFINITIONS) {
         Category category = new Category(definition.title());
         this.categories.add(category);

         for (MobCategory mobCategory : definition.mobCategories()) {
            categoriesByType.put(mobCategory, category);
         }
      }

      for (EntityType<?> entityType : BuiltInRegistries.ENTITY_TYPE) {
         Category category = categoriesByType.get(entityType.getCategory());
         if (category != null) {
            category.entries.add(entityType);
         }
      }

      for (Category category : this.categories) {
         category.entries.sort(Comparator.comparing(this::displayName, String.CASE_INSENSITIVE_ORDER));
      }

      this.applySearchFilter();
   }

   private void applySearchFilter() {
      String query = this.searchText.trim().toLowerCase(Locale.ROOT);
      for (Category category : this.categories) {
         category.visibleEntries.clear();
         for (EntityType<?> entityType : category.entries) {
            if (query.isEmpty() || this.searchKey(entityType).contains(query)) {
               category.visibleEntries.add(entityType);
            }
         }
      }

      this.scrollOffset = 0;
   }

   private String displayName(EntityType<?> entityType) {
      return this.displayNames.computeIfAbsent(entityType, type -> {
         String name = type.getDescription().getString();
         if (name.isBlank()) {
            Identifier identifier = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            name = FontRenderer.capitalizeWords(identifier.getPath().replace('_', ' '));
         }

         return name;
      });
   }

   private String searchKey(EntityType<?> entityType) {
      return this.searchKeys.computeIfAbsent(entityType, type -> {
         Identifier identifier = BuiltInRegistries.ENTITY_TYPE.getKey(type);
         String path = identifier.getPath().replace('_', ' ');
         return (this.displayName(type) + " " + path).toLowerCase(Locale.ROOT);
      });
   }

   private ItemStack icon(EntityType<?> entityType) {
      return this.icons.computeIfAbsent(
         entityType,
         type -> SpawnEggItem.byId(type)
            .map(holder -> holder.value().getDefaultInstance())
            .orElse(ItemStack.EMPTY)
      );
   }

   private boolean isSectionExpanded(Category category) {
      return !this.searchText.isBlank() || this.expandedSections.contains(category.title);
   }

   private void toggleSection(Category category) {
      if (!this.searchText.isBlank()) {
         return;
      }

      if (!this.expandedSections.remove(category.title)) {
         this.expandedSections.add(category.title);
      }
   }

   private void toggleCategory(Category category) {
      boolean allSelected = this.allSelected(category.visibleEntries);
      if (allSelected) {
         for (EntityType<?> entityType : category.visibleEntries) {
            this.registrySetting.removeEntry(entityType);
         }
      } else {
         for (EntityType<?> entityType : category.visibleEntries) {
            this.registrySetting.addEntry(entityType);
         }
      }

      this.scrollOffset = Math.min(this.scrollOffset, this.maxScrollOffset);
   }

   private void toggleEntity(EntityType<?> entityType) {
      if (this.registrySetting.getValue().contains(entityType)) {
         this.registrySetting.removeEntry(entityType);
      } else {
         this.registrySetting.addEntry(entityType);
      }
   }

   private boolean allSelected(List<EntityType<?>> entries) {
      if (entries.isEmpty()) {
         return false;
      }

      for (EntityType<?> entityType : entries) {
         if (!this.registrySetting.getValue().contains(entityType)) {
            return false;
         }
      }

      return true;
   }

   private boolean anySelected(List<EntityType<?>> entries) {
      for (EntityType<?> entityType : entries) {
         if (this.registrySetting.getValue().contains(entityType)) {
            return true;
         }
      }

      return false;
   }

   private void updateLayout() {
      int screenWidth = GuiScaleUtils.getScaledWidth();
      int screenHeight = GuiScaleUtils.getScaledHeight();
      this.fontHeight = FontRenderer.INSTANCE.getHeight();
      this.headerHeight = this.fontHeight + 10;
      this.windowWidth = Math.min(WINDOW_MAX_WIDTH, Math.max(WINDOW_MIN_WIDTH, screenWidth - 40));
      int maximumHeight = Math.min(WINDOW_MAX_HEIGHT, Math.max(120, screenHeight - 40));
      this.windowX = (screenWidth - this.windowWidth) / 2;
      this.windowY = (screenHeight - maximumHeight) / 2;
      this.windowHeight = this.windowExpanded ? maximumHeight : this.headerHeight;
      this.innerX = this.windowX + WINDOW_PADDING;
      this.innerWidth = this.windowWidth - WINDOW_PADDING * 2;
      this.searchY = this.windowY + this.headerHeight + WINDOW_PADDING;
      this.searchHeight = this.fontHeight + 8;
      this.listTop = this.searchY + this.searchHeight + 6;
      this.listBottom = this.windowY + this.windowHeight - WINDOW_PADDING;
      this.listHeight = Math.max(1, this.listBottom - this.listTop);
      this.contentX = this.innerX;
      this.contentWidth = this.innerWidth - SCROLLBAR_WIDTH - 4;
      this.scrollbarX = this.innerX + this.innerWidth - SCROLLBAR_WIDTH;
      this.categoryHeight = Math.max(13, this.fontHeight + 5);
      this.rowHeight = Math.max(ICON_SIZE, this.fontHeight + 7);
      this.checkboxSize = Math.max(9, this.fontHeight);

      if (!this.windowExpanded) {
         this.rows.clear();
         this.contentHeight = 0;
         this.maxScrollOffset = 0;
         this.scrollbarThumbHeight = 0;
         return;
      }

      this.updateRows();
   }

   private void updateRows() {
      int neededHeight = 2;
      for (Category category : this.categories) {
         if (category.visibleEntries.isEmpty()) {
            continue;
         }

         neededHeight += this.categoryHeight + SECTION_GAP;
         if (this.isSectionExpanded(category)) {
            neededHeight += category.visibleEntries.size() * this.rowHeight;
         }
      }

      this.contentHeight = neededHeight;
      this.scrollbarTrackHeight = this.listHeight;
      this.maxScrollOffset = Math.max(0, this.contentHeight - this.listHeight);
      this.scrollOffset = Mth.clamp(this.scrollOffset, 0, this.maxScrollOffset);
      this.rows.clear();
      int rowY = this.listTop - this.scrollOffset + 2;

      for (Category category : this.categories) {
         if (category.visibleEntries.isEmpty()) {
            continue;
         }

         this.rows.add(new Row(category, null, rowY, this.categoryHeight));
         rowY += this.categoryHeight;
         if (this.isSectionExpanded(category)) {
            for (EntityType<?> entityType : category.visibleEntries) {
               this.rows.add(new Row(null, entityType, rowY, this.rowHeight));
               rowY += this.rowHeight;
            }
         }

         rowY += SECTION_GAP;
      }

      this.updateScrollbarThumb();
   }

   private void updateScrollbarThumb() {
      if (this.maxScrollOffset <= 0) {
         this.scrollbarThumbHeight = 0;
         this.scrollbarThumbY = this.listTop;
      } else {
         this.scrollbarThumbHeight = Math.max(
            14, this.scrollbarTrackHeight * this.listHeight / this.contentHeight
         );
         float travel = this.scrollbarTrackHeight - this.scrollbarThumbHeight;
         this.scrollbarThumbY = this.listTop
            + Math.round(travel * (this.scrollOffset / (float)this.maxScrollOffset));
      }
   }

   private void beginScrollbarDrag(double mouseY) {
      this.draggingScrollbar = true;
      if (mouseY >= this.scrollbarThumbY && mouseY <= this.scrollbarThumbY + this.scrollbarThumbHeight) {
         this.scrollbarDragOffset = (int)(mouseY - this.scrollbarThumbY);
      } else {
         this.scrollbarDragOffset = this.scrollbarThumbHeight / 2;
         this.updateScrollFromThumb(mouseY);
      }
   }

   private void updateScrollFromThumb(double mouseY) {
      if (this.maxScrollOffset <= 0) {
         return;
      }

      float travel = this.scrollbarTrackHeight - this.scrollbarThumbHeight;
      if (travel <= 0.0F) {
         return;
      }

      float thumbY = Mth.clamp(
         (float)(mouseY - this.listTop - this.scrollbarDragOffset), 0.0F, travel
      );
      this.scrollOffset = Math.round(thumbY / travel * this.maxScrollOffset);
      this.updateRows();
   }

   private void renderWindow(PoseStack poseStack, double mouseX, double mouseY) {
      Color accentColor = this.accentColor();
      GuiDrawUtils.fillRect(
         poseStack,
         this.windowX + 3,
         this.windowY + 3,
         this.windowX + this.windowWidth + 3,
         this.windowY + this.windowHeight + 3,
         new Color(0, 0, 0, 80)
      );
      GuiDrawUtils.fillRect(
         poseStack,
         this.windowX,
         this.windowY,
         this.windowX + this.windowWidth,
         this.windowY + this.windowHeight,
         this.bodyColor()
      );
      GuiDrawUtils.fillRect(
         poseStack,
         this.windowX + 1,
         this.windowY + 1,
         this.windowX + this.windowWidth - 1,
         this.windowY + this.headerHeight,
         accentColor
      );

      String title = "Select entities";
      float titleWidth = FontRenderer.INSTANCE.getWidth(title);
      FontRenderer.INSTANCE.drawWithShadow(
         poseStack,
         title,
         this.windowX + (this.windowWidth - titleWidth) / 2.0F,
         this.windowY + (this.headerHeight - this.fontHeight) / 2.0F,
         Color.WHITE
      );
      this.drawChevron(
         poseStack,
         this.windowX + this.windowWidth - 14.0F,
         this.windowY + this.headerHeight / 2.0F - 3.0F,
         7.0F,
         this.windowExpanded,
         Color.WHITE
      );
      GuiDrawUtils.drawRectOutline(
         poseStack,
         this.windowX,
         this.windowY,
         this.windowX + this.windowWidth,
         this.windowY + this.windowHeight,
         this.borderColor()
      );

      if (!this.windowExpanded) {
         return;
      }

      this.renderSearch(poseStack, mouseX, mouseY);
      this.renderRows(poseStack, mouseX, mouseY);
   }

   private void renderSearch(PoseStack poseStack, double mouseX, double mouseY) {
      boolean hovered = this.isInside(
         mouseX, mouseY, this.innerX, this.searchY, this.innerWidth, this.searchHeight
      );
      GuiDrawUtils.fillRect(
         poseStack,
         this.innerX,
         this.searchY,
         this.innerX + this.innerWidth,
         this.searchY + this.searchHeight,
         hovered || this.searchFocused ? this.accentColor() : this.borderColor()
      );
      GuiDrawUtils.fillRect(
         poseStack,
         this.innerX + 1,
         this.searchY + 1,
         this.innerX + this.innerWidth - 1,
         this.searchY + this.searchHeight - 1,
         this.searchBackgroundColor()
      );
      this.drawMagnifier(
         poseStack,
         this.innerX + 6,
         this.searchY + this.searchHeight / 2.0F - 3.0F,
         new Color(150, 150, 160, 255)
      );

      int textX = this.innerX + 15;
      int textY = this.searchY + (this.searchHeight - this.fontHeight) / 2;
      float caretWidth = this.searchText.isEmpty()
         ? 0.0F
         : FontRenderer.INSTANCE.getWidth(this.searchText.substring(0, this.searchCursor));
      float overflow = Math.max(0.0F, caretWidth - (this.innerWidth - 20) + 2.0F);
      String displayText = this.searchText.isEmpty() ? "Search..." : this.searchText;
      Color textColor = this.searchText.isEmpty()
         ? new Color(140, 140, 150, 255)
         : this.textColor();
      GuiDrawUtils.flush();
      ScissorStack.push(this.innerX + 14, this.searchY + 2, this.innerWidth - 18, this.searchHeight - 4);
      FontRenderer.INSTANCE.drawWithShadow(
         poseStack, displayText, textX - overflow, textY, textColor
      );
      if (this.searchFocused && this.cursorVisible) {
         float caretX = textX + caretWidth - overflow;
         GuiDrawUtils.fillRect(
            poseStack, caretX, textY, caretX + 1.0F, textY + this.fontHeight, this.textColor()
         );
      }

      GuiDrawUtils.flush();
      ScissorStack.pop();
   }

   private void renderRows(PoseStack poseStack, double mouseX, double mouseY) {
      GuiDrawUtils.flush();
      ScissorStack.push(this.contentX, this.listTop, this.contentWidth, this.listHeight);

      if (this.rows.isEmpty()) {
         String message = this.searchText.isBlank() ? "No entities" : "No matches";
         float messageWidth = FontRenderer.INSTANCE.getWidth(message);
         FontRenderer.INSTANCE.drawWithShadow(
            poseStack,
            message,
            this.contentX + (this.contentWidth - messageWidth) / 2.0F,
            this.listTop + (this.listHeight - this.fontHeight) / 2.0F,
            new Color(150, 150, 160, 255)
         );
      }

      for (Row row : this.rows) {
         if (row.y + row.height < this.listTop || row.y > this.listBottom) {
            continue;
         }

         if (row.category != null) {
            this.renderCategoryRow(poseStack, row, mouseX, mouseY);
         } else if (row.entity != null) {
            this.renderEntityRow(poseStack, row, mouseX, mouseY);
         }
      }

      GuiDrawUtils.flush();
      ScissorStack.pop();
   }

   private void renderCategoryRow(PoseStack poseStack, Row row, double mouseX, double mouseY) {
      Category category = row.category;
      boolean hovered = this.isInside(
         mouseX, mouseY, this.contentX, row.y, this.contentWidth, row.height
      );
      if (hovered) {
         GuiDrawUtils.fillRect(
            poseStack,
            this.contentX,
            row.y,
            this.contentX + this.contentWidth,
            row.y + row.height,
            this.categoryHoverColor()
         );
      }

      boolean allSelected = this.allSelected(category.visibleEntries);
      boolean anySelected = this.anySelected(category.visibleEntries);
      float checkboxX = this.categoryCheckboxX();
      float checkboxY = row.y + (row.height - this.checkboxSize) / 2.0F;
      this.drawCheckbox(
         poseStack,
         checkboxX,
         checkboxY,
         this.checkboxSize,
         allSelected,
         anySelected && !allSelected,
         mouseX,
         mouseY
      );
      this.drawChevron(
         poseStack,
         this.contentX + this.contentWidth - 9.0F,
         row.y + row.height / 2.0F - 2.0F,
         6.0F,
         this.isSectionExpanded(category),
         Color.WHITE
      );

      float labelRight = checkboxX - 6.0F;
      float textWidth = FontRenderer.INSTANCE.getWidth(category.title);
      float textX = this.contentX + (labelRight - this.contentX - textWidth) / 2.0F;
      float textY = row.y + (row.height - this.fontHeight) / 2.0F;
      float lineY = row.y + row.height / 2.0F;
      GuiDrawUtils.fillRect(
         poseStack, this.contentX + 3.0F, lineY, textX - 4.0F, lineY + 1.0F, this.separatorColor()
      );
      GuiDrawUtils.fillRect(
         poseStack,
         textX + textWidth + 4.0F,
         lineY,
         labelRight,
         lineY + 1.0F,
         this.separatorColor()
      );
      FontRenderer.INSTANCE.drawWithShadow(poseStack, category.title, textX, textY, Color.WHITE);
   }

   private void renderEntityRow(PoseStack poseStack, Row row, double mouseX, double mouseY) {
      EntityType<?> entityType = row.entity;
      boolean hovered = this.isInside(
         mouseX, mouseY, this.contentX, row.y, this.contentWidth, row.height
      );
      if (hovered) {
         GuiDrawUtils.fillRect(
            poseStack,
            this.contentX + 1,
            row.y,
            this.contentX + this.contentWidth - 1,
            row.y + row.height,
            this.rowHoverColor()
         );
      }

      int iconX = this.contentX + 3;
      int iconY = row.y + (row.height - ICON_SIZE) / 2;
      ItemStack icon = this.icon(entityType);
      if (!icon.isEmpty()) {
         GuiDrawUtils.drawItem(poseStack, icon, iconX, iconY, 0.0F);
      } else {
         this.drawFallbackIcon(poseStack, iconX, iconY);
      }

      int textX = this.contentX + 22;
      int textY = row.y + (row.height - this.fontHeight) / 2;
      float checkboxX = this.contentX + this.contentWidth - this.checkboxSize - 4.0F;
      int textWidth = Math.max(1, (int)(checkboxX - textX - 4.0F));
      GuiDrawUtils.flush();
      ScissorStack.push(textX, row.y, textWidth, row.height);
      FontRenderer.INSTANCE.drawWithShadow(
         poseStack, this.displayName(entityType), textX, textY, this.textColor()
      );
      GuiDrawUtils.flush();
      ScissorStack.pop();

      float checkboxY = row.y + (row.height - this.checkboxSize) / 2.0F;
      this.drawCheckbox(
         poseStack,
         checkboxX,
         checkboxY,
         this.checkboxSize,
         this.registrySetting.getValue().contains(entityType),
         false,
         mouseX,
         mouseY
      );
   }

   private void renderScrollbar(PoseStack poseStack, double mouseX, double mouseY) {
      if (this.maxScrollOffset <= 0) {
         return;
      }

      GuiDrawUtils.fillRect(
         poseStack,
         this.scrollbarX,
         this.listTop,
         this.scrollbarX + SCROLLBAR_WIDTH,
         this.listBottom,
         new Color(255, 255, 255, 22)
      );
      boolean hovered = this.isInside(
         mouseX, mouseY, this.scrollbarX, this.listTop, SCROLLBAR_WIDTH, this.listHeight
      );
      Color thumbColor = hovered || this.draggingScrollbar
         ? new Color(235, 235, 245, 190)
         : new Color(195, 195, 210, 140);
      GuiDrawUtils.fillRect(
         poseStack,
         this.scrollbarX,
         this.scrollbarThumbY,
         this.scrollbarX + SCROLLBAR_WIDTH,
         this.scrollbarThumbY + this.scrollbarThumbHeight,
         thumbColor
      );
   }

   private void drawCheckbox(
      PoseStack poseStack,
      float x,
      float y,
      float size,
      boolean checked,
      boolean partial,
      double mouseX,
      double mouseY
   ) {
      boolean hovered = this.isInside(mouseX, mouseY, x - 2.0F, y - 2.0F, size + 4.0F, size + 4.0F);
      GuiDrawUtils.fillRect(poseStack, x, y, x + size, y + size, this.borderColor());
      GuiDrawUtils.fillRect(
         poseStack,
         x + 1.0F,
         y + 1.0F,
         x + size - 1.0F,
         y + size - 1.0F,
         hovered ? new Color(58, 58, 70, 240) : this.checkboxBackgroundColor()
      );
      if (checked || partial) {
         float inset = Math.max(2.0F, size * 0.28F);
         if (partial) {
            GuiDrawUtils.fillRect(
               poseStack,
               x + inset,
               y + size / 2.0F - 1.0F,
               x + size - inset,
               y + size / 2.0F + 1.0F,
               this.accentColor()
            );
         } else {
            GuiDrawUtils.fillRect(
               poseStack, x + inset, y + inset, x + size - inset, y + size - inset, this.accentColor()
            );
         }
      }
   }

   private void drawChevron(
      PoseStack poseStack, float x, float y, float size, boolean down, Color color
   ) {
      int steps = Math.max(3, (int)size);
      for (int step = 0; step < steps; step++) {
         float half = down
            ? (steps - step) * size / steps / 2.0F
            : (step + 1) * size / steps / 2.0F;
         if (down) {
            GuiDrawUtils.fillRect(
               poseStack,
               x + size / 2.0F - half,
               y + step,
               x + size / 2.0F + half,
               y + step + 1.0F,
               color
            );
         } else {
            GuiDrawUtils.fillRect(
               poseStack,
               x + step,
               y + size / 2.0F - half,
               x + step + 1.0F,
               y + size / 2.0F + half,
               color
            );
         }
      }
   }

   private void drawMagnifier(PoseStack poseStack, float x, float y, Color color) {
      GuiDrawUtils.fillRect(poseStack, x, y, x + 5.0F, y + 1.0F, color);
      GuiDrawUtils.fillRect(poseStack, x, y + 4.0F, x + 5.0F, y + 5.0F, color);
      GuiDrawUtils.fillRect(poseStack, x, y + 1.0F, x + 1.0F, y + 4.0F, color);
      GuiDrawUtils.fillRect(poseStack, x + 4.0F, y + 1.0F, x + 5.0F, y + 4.0F, color);
      GuiDrawUtils.fillRect(poseStack, x + 4.0F, y + 4.0F, x + 6.0F, y + 6.0F, color);
   }

   private void drawFallbackIcon(PoseStack poseStack, float x, float y) {
      Color shell = new Color(120, 120, 132, 255);
      Color shade = new Color(78, 78, 88, 255);
      GuiDrawUtils.fillRect(poseStack, x + 5.0F, y + 2.0F, x + 11.0F, y + 14.0F, shell);
      GuiDrawUtils.fillRect(poseStack, x + 3.0F, y + 5.0F, x + 13.0F, y + 11.0F, shell);
      GuiDrawUtils.fillRect(poseStack, x + 6.0F, y + 4.0F, x + 9.0F, y + 6.0F, shade);
      GuiDrawUtils.fillRect(poseStack, x + 7.0F, y + 9.0F, x + 11.0F, y + 11.0F, shade);
   }

   private float categoryCheckboxX() {
      return this.contentX + this.contentWidth - 14.0F - this.checkboxSize - 2.0F;
   }

   private void updateCursor(double mouseX, double mouseY) {
      if (this.isInside(mouseX, mouseY, this.windowX, this.windowY, this.windowWidth, this.headerHeight)) {
         cursor = CursorType.POINTER;
         return;
      }

      if (!this.windowExpanded) {
         return;
      }

      if (this.isInside(mouseX, mouseY, this.innerX, this.searchY, this.innerWidth, this.searchHeight)) {
         cursor = CursorType.INPUT;
         return;
      }

      if (this.maxScrollOffset > 0
         && this.isInside(mouseX, mouseY, this.scrollbarX, this.listTop, SCROLLBAR_WIDTH, this.listHeight)) {
         cursor = CursorType.POINTER;
         return;
      }

      for (Row row : this.rows) {
         if (this.isInside(mouseX, mouseY, this.contentX, row.y, this.contentWidth, row.height)) {
            cursor = CursorType.POINTER;
            return;
         }
      }
   }

   private int cursorIndexAt(double mouseX) {
      float caretWidth = this.searchText.isEmpty()
         ? 0.0F
         : FontRenderer.INSTANCE.getWidth(this.searchText.substring(0, this.searchCursor));
      float overflow = Math.max(0.0F, caretWidth - (this.innerWidth - 20) + 2.0F);
      double relativeX = mouseX - (this.innerX + 15) + overflow;
      float bestDifference = Float.MAX_VALUE;
      int bestIndex = 0;

      for (int index = 0; index <= this.searchText.length(); index++) {
         float width = FontRenderer.INSTANCE.getWidth(this.searchText.substring(0, index));
         float difference = (float)Math.abs(width - relativeX);
         if (difference < bestDifference) {
            bestDifference = difference;
            bestIndex = index;
         }
      }

      return bestIndex;
   }

   private boolean isInside(
      double mouseX, double mouseY, float x, float y, float width, float height
   ) {
      return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   private Color accentColor() {
      Color accent = UIModule.INSTANCE.colorSetting.getValue();
      return new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 255);
   }

   private Color bodyColor() {
      return new Color(18, 18, 23, 232);
   }

   private Color borderColor() {
      return new Color(0, 0, 0, 235);
   }

   private Color textColor() {
      return UIModule.INSTANCE.textColorSetting.getValue();
   }

   private Color searchBackgroundColor() {
      return new Color(22, 22, 29, 240);
   }

   private Color checkboxBackgroundColor() {
      return new Color(38, 38, 47, 240);
   }

   private Color rowHoverColor() {
      return new Color(255, 255, 255, 16);
   }

   private Color categoryHoverColor() {
      return new Color(255, 255, 255, 9);
   }

   private Color separatorColor() {
      return new Color(255, 255, 255, 70);
   }

   private record CategoryDefinition(String title, MobCategory... mobCategories) {
   }

   private static final class Category {
      private final String title;
      private final List<EntityType<?>> entries = new ArrayList<>();
      private final List<EntityType<?>> visibleEntries = new ArrayList<>();

      private Category(String title) {
         this.title = title;
      }
   }

   private static final class Row {
      private final Category category;
      private final EntityType<?> entity;
      private final int y;
      private final int height;

      private Row(Category category, EntityType<?> entity, int y, int height) {
         this.category = category;
         this.entity = entity;
         this.y = y;
         this.height = height;
      }
   }
}
