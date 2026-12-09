package dev.oxygen.client.gui.screens;

import com.mojang.blaze3d.platform.InputConstants;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.gui.panels.Panel;
import dev.oxygen.client.gui.panels.ModuleCategoryPanel;
import dev.oxygen.client.gui.components.StringSettingComponent;
import dev.oxygen.client.render.GuiDrawUtils;
import dev.oxygen.client.utils.InterpolatedFloat;
import dev.oxygen.client.render.BlurSource;
import dev.oxygen.client.render.MaskShaderRenderer;
import dev.oxygen.client.gui.CursorType;
import dev.oxygen.client.utils.world.Season;
import dev.oxygen.client.render.RenderUtils;
import dev.oxygen.client.render.ColorUtils;
import dev.oxygen.client.render.FontRenderer;
import dev.oxygen.client.render.GuiProjectionUtils;
import dev.oxygen.client.gui.ScissorStack;
import dev.oxygen.client.render.GuiScaleUtils;
import dev.oxygen.client.modules.client.UIModule;
import dev.oxygen.client.modules.render.BlurModule;
import dev.oxygen.client.OxygenClient;

import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public class ClientScreen extends Screen implements ClientAccess {

   private static final Identifier AERO_TEXTURE = Identifier.fromNamespaceAndPath(
      "oxygen", "textures/aero.png"
   );
   private static final BlurModule BLUR = (BlurModule)ClientContext.getModule(BlurModule.class);
   private static final UIModule UI = (UIModule)ClientContext.getModule(UIModule.class);
   private static final long TRANSITION_DURATION_MILLIS = 150L;
   private static final int MAX_SEASONAL_PARTICLES = 25;
   private static final int PANEL_START_X = 10;
   private static final int PANEL_START_Y = 5;
   private static final int PANEL_GAP = 3;
   private static final float TOOLTIP_BACKGROUND_DEPTH = 500.0F;
   private static final float SCREEN_CONTENT_DEPTH = 1000.0F;

   public static CursorType cursor = CursorType.STANDARD;
   protected final ArrayList<Panel> panels = new ArrayList<>();
   protected final List<SnowflakeParticle> seasonalParticles = new ArrayList<>();
   protected final InterpolatedFloat hoverMouseX = new InterpolatedFloat(
      2.5F,
      true
   );
   protected final InterpolatedFloat hoverMouseY = new InterpolatedFloat(
      2.5F,
      true
   );
   protected boolean panelDragging = false;
   protected float guiScale;
   protected boolean closing;
   protected String tooltipText = "";
   protected long lastHoverTime = 0L;
   protected long transitionStartedAt;
   private Screen parentScreen;
   protected boolean escapeCloseAllowed;
   private boolean skipOpeningTransition;
   private GuiGraphicsExtractor pendingRenderGraphics;
   private int pendingRenderMouseX;
   private int pendingRenderMouseY;
   private float pendingRenderPartialTick;

   public Screen getParentScreen() {
      return this.parentScreen;
   }

   public boolean isClosing() {
      return this.closing;
   }

   public void suppressEscapeClose() {
      this.escapeCloseAllowed = false;
   }

   public void markHovered() {
      this.lastHoverTime = System.currentTimeMillis();
   }

   public void resetSeasonalParticles() {
      this.seasonalParticles.clear();

      for (int particleIndex = 0;
         particleIndex
            < MAX_SEASONAL_PARTICLES;
         particleIndex++
      ) {
         this.seasonalParticles.add(new SnowflakeParticle());
      }
   }

   public float getTransitionOpacity() {
      float opacity = (float)(System.currentTimeMillis() - this.transitionStartedAt)
         / TRANSITION_DURATION_MILLIS;
      if (this.closing) {
         opacity = 1.0F
            - opacity;
      }

      return Mth.clamp(
         opacity,
         0.0F,
         1.0F
      );
   }

   public void setPanelDragging(boolean dragging) {
      this.panelDragging = dragging;
   }

   public boolean hasMenuParent() {
      return this.getParentScreen() instanceof TitleScreen
         || this.getParentScreen() instanceof DisconnectedScreen
         || this.getParentScreen() instanceof JoinMultiplayerScreen;
   }

   public boolean isPanelDragging() {
      return this.panelDragging;
   }

   public float getGuiScale() {
      return this.guiScale;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   protected ClientScreen() {
      super(Component.literal(OxygenClient.NAME));
      this.resetSeasonalParticles();
   }

   protected void reset() {
      this.lastHoverTime = 0L;
   }

   public void onMouseClick(double mouseX, double mouseY, int button) {
   }

   public void setTooltipText(String text) {
      this.tooltipText = text;
   }

   @Override
   public void tick() {
      if (this.closing
         && System.currentTimeMillis() - this.transitionStartedAt >= TRANSITION_DURATION_MILLIS) {
         for (Panel panel : this.panels) {
            panel.setDragging(false);
         }

         if (this.parentScreen != null) {
            ClientAccess.oxygenMinecraft.gui.setScreen(
               this.parentScreen
            );
         } else {
            this.onClose();
         }

         this.setParentScreen(null);
      }
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent event) {
      event = new MouseButtonEvent(
         event.x()
            / GuiScaleUtils.calculateScaleMultiplier(this.guiScale),
         event.y()
            / GuiScaleUtils.calculateScaleMultiplier(this.guiScale),
         event.buttonInfo()
      );

      for (int panelIndex = this.panels.size() - 1; panelIndex >= 0; panelIndex--) {
         Panel panel = this.panels
            .get(panelIndex);
         panel.setDragging(false);
         panel.mouseReleased(
            event.x(), event.y(), event.button()
         );
      }

      this.onMouseRelease(
         event.x(), event.y(), event.button()
      );
      return super.mouseReleased(event);
   }

   @Override
   public boolean charTyped(CharacterEvent event) {
      String characters = event.codepointAsString();
      if (characters.isEmpty()) {
         return super.charTyped(event);
      }

      if (this instanceof ClickGuiScreen clickGui
         && clickGui.getEditingSetting() instanceof StringSettingComponent stringSetting) {
         stringSetting.charTyped(characters);
         return true;
      }

      for (int panelIndex = this.panels.size() - 1; panelIndex >= 0; panelIndex--) {
         this.panels.get(panelIndex)
            .charTyped(characters.charAt(0));
      }

      return super.charTyped(event);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (this.closing) {
         return false;
      }

      event = new MouseButtonEvent(
         event.x()
            / GuiScaleUtils.calculateScaleMultiplier(this.guiScale),
         event.y()
            / GuiScaleUtils.calculateScaleMultiplier(this.guiScale),
         event.buttonInfo()
      );
      boolean handledByScreen = super.mouseClicked(event, doubleClick);
      Panel draggedPanel = null;

      for (int panelIndex = this.panels.size() - 1; panelIndex >= 0; panelIndex--) {
         Panel panel = this.panels
            .get(panelIndex);
         if (panel.isMouseOverHeader(event.x(), event.y())
            && event.button() == InputConstants.MOUSE_BUTTON_LEFT
            && draggedPanel == null) {
            draggedPanel = panel;
            panel.setDragging(true);
            panel.dragOffsetX = (int)(
               event.x()
                  - panel.getX()
            );
            panel.dragOffsetY = (int)(
               event.y()
                  - panel.getY()
            );
         }

         panel.mouseClicked(
            event.x(), event.y(), event.button()
         );
      }

      if (draggedPanel != null) {
         this.panels.remove(draggedPanel);
         this.panels.add(draggedPanel);
      }

      // Clicking anywhere outside the setting being edited must end that edit. Otherwise the
      // stale editing setting keeps swallowing key presses (for example while rebinding a key).
      if (this instanceof ClickGuiScreen clickGui
         && clickGui.getEditingSetting() != null
         && !clickGui.getEditingSetting().isMouseOver(event.x(), event.y())) {
         clickGui.setEditingSetting(null);
      }

      this.reset();
      this.onMouseClick(
         event.x(), event.y(), event.button()
      );
      return handledByScreen;
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      double scale = GuiScaleUtils.calculateScaleMultiplier(this.guiScale);
      mouseX /= scale;
      mouseY /= scale;
      if (verticalAmount != 0.0) {
         for (Panel panel : this.panels) {
            if (!panel.isDragging()) {
               panel.mouseScrolled(mouseX, mouseY, verticalAmount);
            }
         }
      }

      return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
   }

   public void renderContents(
      GuiGraphicsExtractor graphics, PoseStack poseStack, int mouseX, int mouseY, float partialTick
   ) {
   }

   public void onMouseRelease(double mouseX, double mouseY, int button) {
   }

   public ArrayList<Panel> getPanels() {
      return this.panels;
   }

   public void setParentScreen(Screen screen) {
      this.parentScreen = screen;
   }

   @Override
   protected void init() {
      int screenWidth = ClientAccess.oxygenMinecraft.getWindow().getGuiScaledWidth();
      int screenHeight = ClientAccess.oxygenMinecraft.getWindow().getGuiScaledHeight();
      if (this.getParentScreen()
         != null) {
         this.getParentScreen()
            .init(screenWidth, screenHeight);
      }

      if (!this.isWorldUnavailable()) {
         this.hoverMouseX
            .setValue(
               screenWidth
                  / 2.0F
            );
         this.hoverMouseY
            .setValue(
               screenHeight
                  / 2.0F
            );
      }

      this.panelDragging = false;
      this.getPanels()
         .forEach(panel -> panel.setDragging(false));
      this.guiScale = UIModule.INSTANCE
         .scaleSetting
         .getValue();
      this.closing = false;

      for (Panel panel : this.panels) {
         panel.init();
      }

      if (this.skipOpeningTransition) {
         this.transitionStartedAt = -TRANSITION_DURATION_MILLIS;
         this.skipOpeningTransition = false;
      } else {
         this.transitionStartedAt = System.currentTimeMillis();
      }
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      this.escapeCloseAllowed = true;

      if (this instanceof ClickGuiScreen clickGui
         && clickGui.getEditingSetting() != null) {
         clickGui.getEditingSetting().keyPressed(event.key());
      } else {
         for (int panelIndex = this.panels.size() - 1; panelIndex >= 0; panelIndex--) {
            this.panels.get(panelIndex)
               .keyPressed(event.key());
         }
      }

      if (event.key() == InputConstants.KEY_ESCAPE && this.escapeCloseAllowed) {
         this.closeWithTransition();
      }

      return false;
   }

   @Override
   public void onClose() {
      super.onClose();
      CursorType.STANDARD.apply();
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      this.pendingRenderGraphics = graphics;
      this.pendingRenderMouseX = mouseX;
      this.pendingRenderMouseY = mouseY;
      this.pendingRenderPartialTick = partialTick;
   }

   public static void renderPendingScreen() {
      if (ClientAccess.oxygenMinecraft.gui.screen() instanceof ClientScreen screen) {
         screen.renderPendingScreenState();
      }
   }

   private void renderPendingScreenState() {
      GuiGraphicsExtractor graphics = this.pendingRenderGraphics;
      if (graphics == null) {
         return;
      }
      this.pendingRenderGraphics = null;
      GuiProjectionUtils.beginGuiProjection();
      try {
         this.extractClientRenderState(
            graphics,
            this.pendingRenderMouseX,
            this.pendingRenderMouseY,
            this.pendingRenderPartialTick
         );
      } finally {
         RenderUtils.setRenderColor(
            1.0F,
            1.0F,
            1.0F,
            1.0F
         );
         GuiScaleUtils.restoreGuiScale();
         GuiProjectionUtils.restoreProjection();
      }
   }

   private void extractClientRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      PoseStack poseStack = GuiProjectionUtils.toPoseStack(graphics);
      this.hoverMouseX
         .setTarget(mouseX);
      this.hoverMouseY
         .setTarget(mouseY);
      float hoverX = this.hoverMouseX
         .updateAndGet();
      float hoverY = this.hoverMouseY
         .updateAndGet();
      poseStack.translate(
         0.0F,
         0.0F,
         SCREEN_CONTENT_DEPTH
      );
      cursor.apply();
      cursor = CursorType.STANDARD;
      this.seasonalParticles
         .removeIf(SnowflakeParticle::isExpired);
      if (this.seasonalParticles.size() < MAX_SEASONAL_PARTICLES) {
         this.seasonalParticles.add(new SnowflakeParticle());
      }

      RenderUtils.setRenderColor(
         1.0F,
         1.0F,
         1.0F,
         this.getTransitionOpacity()
      );
      float scale = (float)GuiScaleUtils.calculateScaleMultiplier(this.guiScale);
      GuiScaleUtils.applyGuiScale(this.guiScale);
      poseStack.scale(
         scale,
         scale,
         1.0F
      );
      mouseX = (int)(mouseX / scale);
      mouseY = (int)(mouseY / scale);
      hoverX /= scale;
      hoverY /= scale;
      this.tooltipText = "";
      this.renderBackgroundOverlay(poseStack);
      if (UI.aeroSetting.getValue()) {
         this.renderAeroPanels(poseStack);
      }

      float blurStrength = BLUR.getRadius()
         * this.getTransitionOpacity();
      if (!this.isClosing()
         && BLUR.isToggled()
         && !(this.hasMenuParent() && this.isWorldUnavailable())) {
         GuiDrawUtils.flush();
         MaskShaderRenderer.renderBlur(
            () -> {
               for (Panel blurPanel : this.getPanels()) {
                  float expansion = blurPanel.getExpansionValue();
                  float expandedContentHeight = (
                        blurPanel.getHeight()
                           - blurPanel.getHeaderHeight()
                     )
                     * expansion;
                  GuiDrawUtils.fillRect(
                     poseStack,
                     blurPanel.getX(),
                     blurPanel.getY(),
                     blurPanel.getX()
                        + blurPanel.getWidth(),
                     blurPanel.getY()
                           + blurPanel.getHeaderHeight()
                        + expandedContentHeight,
                     -1
                  );
               }

               GuiDrawUtils.flush();
            },
            blurStrength,
            UI.aeroSetting.getValue() ? BlurSource.LIVE : BlurSource.SCENE
         );
      }

      if (Season.WINTER
         .containsMonth(LocalDate.now().getMonthValue())) {
         for (SnowflakeParticle particle : this.seasonalParticles) {
            particle.render(poseStack);
         }
      }

       for (Panel panel : this.panels) {
         panel.updateDragPosition(mouseX, mouseY);
         panel.render(poseStack, mouseX, mouseY);
      }

      if (!this.tooltipText.isBlank()) {
         GuiDrawUtils.flush();
         String[] tooltipLines = this.tooltipText.split("\n");
         float tooltipWidth = 0.0F;

         for (String tooltipLine : tooltipLines) {
            float lineWidth = FontRenderer.INSTANCE
               .getWidth(tooltipLine);
            if (lineWidth > tooltipWidth) {
               tooltipWidth = lineWidth;
            }
         }

         float tooltipLeft = hoverX
            + 9.0F;
         float tooltipRight = hoverX
            + tooltipWidth
            + 10.0F;
         if (tooltipRight
            > GuiScaleUtils.getScaledWidth()) {
            tooltipLeft = hoverX
               - tooltipWidth
               - 2.0F;
            tooltipRight = hoverX
               - 1.0F;
         }

         float blurLeft = tooltipLeft;
         float blurRight = tooltipRight;
         int blurY = (int)hoverY;
         float tooltipBottom = hoverY
            - 1.0F
            + (
                  FontRenderer.INSTANCE
                        .getHeight()
                     + 1.0F
               )
               * tooltipLines.length;
         MaskShaderRenderer.renderBlur(
            () -> RenderUtils.INSTANCE
               .fillRect(
                  poseStack,
                  blurLeft,
                  blurY
                     - 1.0F,
                  blurRight,
                  tooltipBottom,
                  ColorUtils.packArgb(10, 10, 10, 140)
               ),
            6.0F
         );
         poseStack.pushPose();
         poseStack.translate(0.0F, 0.0F, TOOLTIP_BACKGROUND_DEPTH);
         RenderUtils.INSTANCE
            .fillRect(
               poseStack,
               tooltipLeft,
               hoverY
                  - 1.0F,
               tooltipRight,
               tooltipBottom,
               new Color(10, 10, 10, 80)
            );
         int lineIndex = 0;

         for (String tooltipLine : tooltipLines) {
            FontRenderer.INSTANCE
               .drawWithShadow(
                  poseStack,
                  tooltipLine,
                  tooltipLeft
                     + 1.0F,
                  hoverY
                     + (
                           FontRenderer.INSTANCE
                                 .getHeight()
                              + 1.0F
                        )
                        * lineIndex,
                  Color.white
               );
            lineIndex++;
         }

         this.lastHoverTime = System.currentTimeMillis();
         poseStack.popPose();
      } else if (this.lastHoverTime != 0L
         && System.currentTimeMillis() > this.lastHoverTime + 750L) {
         this.lastHoverTime = 0L;
      }

      this.renderContents(graphics, poseStack, mouseX, mouseY, partialTick);
      GuiDrawUtils.flush();
      poseStack.translate(
         0.0F,
         0.0F,
         -SCREEN_CONTENT_DEPTH
      );
   }

   public void open() {
         if (ClientAccess.oxygenMinecraft.gui.screen() == this) {
         return;
      }
      if (ClientAccess.oxygenMinecraft.gui.screen() instanceof ClientScreen previousScreen) {
         this.setParentScreen(
            previousScreen.parentScreen
         );
         previousScreen.setParentScreen(null);
         this.skipOpeningTransition = true;
      } else {
         this.setParentScreen(
            ClientAccess.oxygenMinecraft.gui.screen()
         );
      }

      ClientAccess.oxygenMinecraft.gui.setScreen(this);
   }

   public void closeWithTransition() {
      if (!this.closing) {
         this.panelDragging = false;
         this.transitionStartedAt = System.currentTimeMillis();
         if (UIModule.INSTANCE.isToggled()) {
            UIModule.INSTANCE
               .toggle();
         }
      } else {
         this.onClose();
      }

      this.closing = true;
   }

   public void resetPanelPositions() {
      this.resetSeasonalParticles();
      this.panels
         .sort(
            Comparator.comparing(
               (Object panelEntry) -> panelEntry instanceof ModuleCategoryPanel categoryPanel
                  ? categoryPanel.category.ordinal()
                  : 100
            )
         );
      int panelX = PANEL_START_X;

      for (Panel panel : this.panels) {
         panel.setX(
            panelX
         );
         panel.setY(PANEL_START_Y);
         panelX += panel.getWidth()
            + PANEL_GAP;
      }
   }

   public void renderAeroPanels(PoseStack poseStack) {
      int textureAlpha = RenderUtils.getRenderColor()[3]
         / (2);
      int textureColor = ARGB.color(textureAlpha, -1);

      for (Panel panel : this.getPanels()) {
         int outlinePadding = UI.lineSetting.getValue() ? 2 : 0;
         int panelX = panel.getX();
         int panelY = panel.getY();
         float expansion = panel.getExpansionValue();
         float contentHeight = panel.getHeight()
            - panel.getHeaderHeight();
         float panelWidth = panel.getWidth();
         if (UI.lineSetting.getValue()) {
            panelX--;
            panelY--;
            panelWidth += 2.0F;
         } else {
            contentHeight -= outlinePadding;
         }

         contentHeight *= expansion;
         poseStack.pushPose();
         poseStack.translate(panelX, panelY, 0.0F);
         ScissorStack.push(
            panelX,
            panelY,
            (int)panelWidth,
            (int)Math.floor(
               panel.getHeaderHeight()
                  + contentHeight
                  + outlinePadding
            )
         );
         GuiDrawUtils.drawTexture(
            poseStack,
            AERO_TEXTURE,
            (int)(
               -300.0F + panelX / 3.0F
            ),
            0,
            0.0F,
            0.0F,
            600,
            450,
            600,
            450,
            textureColor
         );
         RenderUtils.getEntityBuffers().endBatch();
         ScissorStack.pop();
         poseStack.popPose();
      }
   }

   public void renderBackgroundOverlay(PoseStack poseStack) {
      GuiDrawUtils.fillRect(
         poseStack,
         0.0F,
         0.0F,
         GuiScaleUtils.getScaledWidth(),
         GuiScaleUtils.getScaledHeight(),
         UIModule.INSTANCE.tintSetting.getValue()
      );
      GuiDrawUtils.fillVerticalGradient(
         poseStack,
         0.0F,
         0.0F,
         GuiScaleUtils.getScaledWidth(),
         GuiScaleUtils.getScaledHeight(),
         ColorUtils.toArgb(
            UIModule.INSTANCE.gradientColorSetting.getValue(), 0
         ),
         (UIModule.INSTANCE.gradientColorSetting.getValue())
            .hashCode()
      );
      GuiDrawUtils.flush(false);
   }

}
