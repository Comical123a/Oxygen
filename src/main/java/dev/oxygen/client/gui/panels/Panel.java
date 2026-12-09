package dev.oxygen.client.gui.panels;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.gui.ClickGuiStyle;
import dev.oxygen.client.gui.ClickGuiTheme;
import dev.oxygen.client.gui.screens.ClientScreen;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.render.GuiDrawUtils;
import dev.oxygen.client.utils.InterpolatedFloat;
import dev.oxygen.client.utils.FloatAnimation;
import dev.oxygen.client.utils.ClampedInterpolatedFloat;
import dev.oxygen.client.utils.inventory.RegistryContainer;
import dev.oxygen.client.render.ColorUtils;
import dev.oxygen.client.gui.GuiElement;
import dev.oxygen.client.render.FontRenderer;
import dev.oxygen.client.gui.ScissorStack;
import dev.oxygen.client.render.GuiScaleUtils;
import dev.oxygen.client.modules.client.UIModule;
import dev.oxygen.client.settings.NamedEntry;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;

public class Panel implements RegistryContainer, GuiElement, NamedEntry {
   public final ArrayList<GuiElement> children = new ArrayList<>();
   protected final ClampedInterpolatedFloat expansionAnimation = new ClampedInterpolatedFloat(
      () -> 2.0F,
      true
   );
   private final InterpolatedFloat scrollAnimation = new InterpolatedFloat(
      () -> this.getUiModule().animSpeedSetting.getValue()
         * 2.0F,
      true
   );
   private final FloatAnimation topScrollFadeAnimation = new FloatAnimation();
   private final FloatAnimation bottomScrollFadeAnimation = new FloatAnimation();
   private final FloatAnimation headerAlphaAnimation = new FloatAnimation();
   private final String name;
   protected final int baseWidth;
   protected final ClickGuiStyle clickGuiStyle;
   public int dragOffsetX;
   public int dragOffsetY;
   protected boolean expanded;
   protected int y;
   protected int x;
   protected boolean dragging;
   private int height;
   private int contentHeight;
   private boolean heightLimitDisabled;
   private int scrollOffset;
   private int scrollRecoveryCounter;

   private static final float SCROLL_RECOVERY_FPS_BASE = 200.0F;
   private static final float SCROLL_RECOVERY_SPEED = 20.0F;
   private static final int SLOW_FRAME_RATE = 40;
   private static final int MAX_SCROLL_OVERSHOOT = 40;

   public void updateLayout() {
      int animatedScrollOffset = (int)this.scrollAnimation
         .getValue();
      int nextYOffset = this.getHeaderHeight()
         + 1
         + animatedScrollOffset;

      for (GuiElement child : this.children) {
         if (!this.isChildVisible(child)) {
            child.setYOffset(0);
         } else {
            child.setYOffset(nextYOffset);
            nextYOffset += child.getHeight();
         }
      }

      int heightLimit = this.getHeightLimit();
      this.contentHeight = this.expansionAnimation
               .getValue()
            == 0.0F
         ? this.getHeaderHeight()
            + 1
         : nextYOffset - animatedScrollOffset;
      if (this.heightLimitDisabled) {
         this.height = this.contentHeight;
      } else {
         this.height = Math.min(
            this.contentHeight, heightLimit
         );
      }
   }

   private void recoverScrollOffset() {
      if (!this.heightLimitDisabled) {
         int minimumOffset = Math.min(
            -this.contentHeight
               + this.height,
            0
         );
         byte maximumOffset = 0;
         int framesPerSecond = ClientContext.frameTiming.getFramesPerSecond();
         float recoveryDivisor = framesPerSecond / SCROLL_RECOVERY_FPS_BASE
            * SCROLL_RECOVERY_SPEED;
         if (framesPerSecond <= SLOW_FRAME_RATE) {
            recoveryDivisor /= 2.0F;
         }

         if (this.scrollOffset < minimumOffset) {
            this.scrollOffset = this.scrollOffset
               + (int)Math.min(
                  this.scrollRecoveryCounter++ / recoveryDivisor,
                  minimumOffset - this.scrollOffset
               );
         } else if (this.scrollOffset > maximumOffset) {
            this.scrollOffset = this.scrollOffset
               - (int)Math.min(
                  this.scrollRecoveryCounter++ / recoveryDivisor,
                  this.scrollOffset - maximumOffset
               );
         } else {
            this.scrollRecoveryCounter = 0;
         }

         this.scrollOffset = Mth.clamp(
            this.scrollOffset,
            minimumOffset - MAX_SCROLL_OVERSHOOT,
            maximumOffset + MAX_SCROLL_OVERSHOOT
         );
      }
   }

   public void disableHeightLimit() {
      this.heightLimitDisabled = true;
   }

   protected int getHeightLimit() {
      float guiScale = 1.0F;
      if (ClientAccess.oxygenMinecraft.gui.screen() instanceof ClientScreen clientScreen
         )
       {
         guiScale = clientScreen.getGuiScale();
      }

      return (int)((GuiScaleUtils.getBaseScaledHeight() - 50) / guiScale);
   }

   @Override
   public int getHeight() {
      return this.height;
   }

   public ArrayList getChildren() {
      return this.children;
   }

   public void setExpanded(boolean expanded) {
      this.expanded = expanded;
   }

   public void setX(int x) {
      this.x = x;
   }

   public int getWidth() {
      return this.baseWidth
         + (UIModule.INSTANCE
               .styleSetting
               .getValue())
            .getWidthPadding();
   }

   public void setDragging(boolean requestedDragging) {
      if (requestedDragging
         && !ClientContext.getClickGui()
            .isPanelDragging()) {
         ClientContext.getClickGui()
            .setPanelDragging(
               true
            );
         this.dragging = true;
      } else {
         if (ClientContext.getClickGui()
            .isPanelDragging()) {
            ClientContext.getClickGui()
               .setPanelDragging(
                  false
               );
         }

         this.dragging = false;
      }
   }

   public boolean isDragging() {
      return this.dragging;
   }

   private static double getDragScale() {
      return GuiScaleUtils.getScaleMultiplier();
   }

   public void updateDragPosition(int mouseX, int mouseY) {
      if (this.dragging) {
         double guiScale = getDragScale();
         this.setX(
            (int)Math.clamp(
               mouseX - this.dragOffsetX,
               0.0,
               ClientAccess.oxygenMinecraft.getWindow().getGuiScaledWidth()
                     / guiScale
                  - this.getWidth()
            )
         );
         this.setY(
            (int)Math.clamp(
               mouseY - this.dragOffsetY,
               0.0,
               ClientAccess.oxygenMinecraft.getWindow().getGuiScaledHeight()
                     / guiScale
                  - this.getHeight()
            )
         );
      }
   }

   public float getExpansionValue() {
      return this.expansionAnimation
         .getValue();
   }

   @Override
   public void keyPressed(int keyCode) {
      if (this.expanded) {
         for (GuiElement child : this.children) {
            child.keyPressed(keyCode);
         }
      }
   }

   public void setY(int y) {
      this.y = y;
   }

   public int getHeaderHeight() {
      if (this.clickGuiStyle == ClickGuiStyle.METEOR) {
         return 14;
      } else {
         return this.clickGuiStyle == ClickGuiStyle.CUSTOM
            ? 18
            : this.getUiModule().styleSetting.getValue()
                  == UIModule.StyleChoice.SLIM
               ? (int)(12L)
               : (int)(14L);
      }
   }

   @Override
   public String getName() {
      return this.name;
   }

   public Panel(String name) {
      this(name, 92, ClickGuiStyle.DEFAULT);
   }

   public Panel(String name, int baseWidth) {
      this(name, baseWidth, ClickGuiStyle.DEFAULT);
   }

   public Panel(String name, int baseWidth, ClickGuiStyle clickGuiStyle) {
      this.name = name;
      this.baseWidth = baseWidth;
      this.clickGuiStyle = clickGuiStyle == null ? ClickGuiStyle.DEFAULT : clickGuiStyle;
      this.dragOffsetX = 0;
      this.expanded = true;
      this.y = 5;
      this.x = 5;
      this.dragging = false;
      this.expansionAnimation.setValue(1.0F);
      this.headerAlphaAnimation
         .setValue(
            1.0F
         );
   }

   public ClickGuiStyle getClickGuiStyle() {
      return this.clickGuiStyle;
   }

   public ModuleCategory getCategory() {
      return null;
   }

   public Color getAccentColor() {
      if (this.clickGuiStyle == ClickGuiStyle.METEOR) {
         ModuleCategory category = this.getCategory();
         return category == null
            ? ClickGuiTheme.METEOR_TEXT
            : ClickGuiTheme.meteorCategory(category);
      } else {
         return this.clickGuiStyle == ClickGuiStyle.CUSTOM
            ? ClickGuiTheme.customAccent()
            : UIModule.INSTANCE.colorSetting.getValue();
      }
   }

   private Color getBodyColor() {
      if (this.clickGuiStyle == ClickGuiStyle.METEOR) {
         return ClickGuiTheme.METEOR_BODY;
      } else {
         return this.clickGuiStyle == ClickGuiStyle.CUSTOM
            ? ClickGuiTheme.CUSTOM_BODY
            : UIModule.INSTANCE.backgroundSetting.getValue();
      }
   }

   private Color getHeaderColor(Color accentColor) {
      if (this.clickGuiStyle == ClickGuiStyle.METEOR) {
         return accentColor;
      } else {
         return this.clickGuiStyle == ClickGuiStyle.CUSTOM
            ? ClickGuiTheme.CUSTOM_HEADER
            : this.applyHeaderAlpha(accentColor);
      }
   }

   private Color getBorderColor() {
      return this.clickGuiStyle == ClickGuiStyle.METEOR
         ? ClickGuiTheme.METEOR_BORDER
         : ClickGuiTheme.CUSTOM_BORDER;
   }

   @Override
   public boolean register(Object child) {
      return this.registerChild(
         (GuiElement)child
      );
   }

   @Override
   public void init() {
      if (this.expanded) {
         for (GuiElement child : this.children) {
            child.init();
         }
      }
   }

   @Override
   public boolean unregister(Object child) {
      GuiElement element = (GuiElement)child;

      return this.getRegistry().add(element);
   }

   public int getY() {
      return this.y;
   }

   @Override
   public List<GuiElement> getRegistry() {
      return this.children;
   }

   public int getX() {
      return this.x;
   }

   private void renderScrollFade(PoseStack poseStack, float fadeAmount, boolean top) {
      float expansionValue = this.getExpansionValue();
      if (expansionValue
         < 1.0F) {
         fadeAmount *= expansionValue;
      }

      Color uiColor = this.getAccentColor();
      int startColor = ColorUtils.toArgb(uiColor, 0);
      int endColor = ColorUtils.toArgb(
         uiColor,
         0.3F
            * fadeAmount
      );
      if (top) {
         startColor = endColor;
         endColor = ColorUtils.toArgb(uiColor, 0);
      }

      if (fadeAmount != 0.0F) {
         GuiDrawUtils.fillVerticalGradient(
            poseStack,
            this.x,
            top
               ? this.y
                  + this.getHeaderHeight()
               : this.y
                  + this.height * expansionValue
                  - 10.0F,
            this.getWidth(),
            10.5F,
            startColor,
            endColor
         );
      }
   }

   public void addChildren(GuiElement... children) {
      for (GuiElement child : children) {
         this.addChild(child);
      }
   }

   @Override
   public void render(PoseStack poseStack, double mouseX, double mouseY) {
      Color uiColor = this.getAccentColor();
      boolean styled = this.clickGuiStyle != ClickGuiStyle.DEFAULT;
      this.expansionAnimation.setTarget(this.expanded ? 1.0F : 0.0F);
      float expansionValue = this.expansionAnimation
         .updateAndGet();
      this.scrollAnimation
         .setTarget(
            this.scrollOffset
         );
      this.scrollAnimation
         .updateAndGet();
      this.headerAlphaAnimation
         .setTarget(
            expansionValue
                  > 0.25F
               || this.isMouseOverHeader(mouseX, mouseY),
            200L
         );
      float headerVerticalOffset = styled
         ? 0.0F
         : this.getUiModule().lineSetting.getValue()
            ? 0.0F
            : 0.5F;
      if (styled) {
         float windowBottom = this.y + Math.max(
            this.getHeaderHeight(),
            this.height * expansionValue
         );
         GuiDrawUtils.fillRect(
            poseStack,
            this.x - 1,
            this.y - 1,
            this.x + this.getWidth() + 1.0F,
            windowBottom + 1.0F,
            this.getBorderColor()
         );
      }

      GuiDrawUtils.fillRect(
         poseStack,
         this.x,
         this.y,
         this.x
            + this.getWidth(),
         this.y
               + this.getHeaderHeight()
            + headerVerticalOffset,
         this.getHeaderColor(uiColor)
      );
      if (this.clickGuiStyle == ClickGuiStyle.CUSTOM) {
         GuiDrawUtils.fillRect(
            poseStack,
            this.x,
            this.y,
            this.x + 3.0F,
            this.y + this.getHeaderHeight(),
            uiColor
         );
      }

      float titleWidth = FontRenderer.INSTANCE
         .getWidth(this.name);
      float titleX = this.clickGuiStyle == ClickGuiStyle.METEOR
         ? this.x + (this.getWidth() - titleWidth) / 2.0F
         : this.x + (this.clickGuiStyle == ClickGuiStyle.CUSTOM ? 7 : 2);
      FontRenderer.INSTANCE
         .drawWithShadow(
            poseStack,
            this.name,
            titleX,
            this.y
               + this.getHeaderHeight()
                  / 2.0F
               - FontRenderer.INSTANCE
                     .getHeight()
                  / 2.0F
               + headerVerticalOffset,
            styled ? Color.white : this.applyHeaderAlpha(Color.white)
         );
      if (expansionValue != 0.0F) {
         GuiDrawUtils.flush();
         ScissorStack.push(
            this.x - 1,
            this.y
               + this.getHeaderHeight(),
            this.getWidth() + 1,
            (int)(this.height * expansionValue)
               + 1
               - this.getHeaderHeight()
         );
      }

      Color backgroundColor = this.getBodyColor();
      if (expansionValue > 0.0F && (!this.children.isEmpty() || styled)) {
         GuiDrawUtils.fillRect(
            poseStack,
            this.x,
            this.y
               + this.getHeaderHeight(),
            this.x
               + this.getWidth(),
            this.y
                  + this.height
               + 0.5F,
            backgroundColor
         );
         this.children
            .forEach(
               child -> {
                  if (this.isChildVisible(child)) {
                     child.update(mouseX, mouseY);
                     int childYOffset = child.getYOffset();
                     if (childYOffset <= this.height
                        && childYOffset + child.getHeight() >= 0) {
                        child.render(poseStack, mouseX, mouseY);
                     }
                  }
               }
            );
      }

      if (expansionValue != 0.0F) {
         GuiDrawUtils.flush();
         ScissorStack.pop();
      }

      poseStack.pushPose();
      poseStack.translate(
         0.0F,
         0.0F,
         500.0F
      );
      this.bottomScrollFadeAnimation
         .setTarget(
            this.scrollOffset
               > Math.min(
                  -this.contentHeight
                     + this.height,
                  0
               ),
            200L
         );
      this.topScrollFadeAnimation
         .setTarget(
            this.scrollOffset < 0, 200L
         );
      this.renderScrollFade(
         poseStack,
         this.bottomScrollFadeAnimation
            .getValue(),
         false
      );
      this.renderScrollFade(
         poseStack,
         this.topScrollFadeAnimation
            .getValue(),
         true
      );
      if (UIModule.INSTANCE.lineSetting.getValue() || styled) {
         float outlineHeight = (int)(this.height * expansionValue)
            + 0.5F;
         if (outlineHeight
            <= this.getHeaderHeight()
               + (2)) {
            outlineHeight = this.getHeaderHeight();
         }

         GuiDrawUtils.drawRectOutline(
            poseStack,
            this.x - 1,
            this.y - 1,
            this.x
               + this.getWidth(),
            this.y + outlineHeight,
            styled
               ? ColorUtils.withAlpha(uiColor, this.clickGuiStyle == ClickGuiStyle.METEOR ? 0.35F : 0.55F)
               : this.applyHeaderAlpha(uiColor)
         );
      }

      poseStack.popPose();
      this.recoverScrollOffset();
      this.updateLayout();
      GuiDrawUtils.flush();
   }

   protected boolean isChildVisible(GuiElement child) {
      return true;
   }

   public void addChild(GuiElement child) {
      this.children.add(child);
   }

   @Override
   public boolean isMouseOver(double mouseX, double mouseY) {
      return mouseX >= this.x
         && mouseX
            <= this.x
               + this.getWidth()
         && mouseY >= this.y
         && mouseY
            <= this.y
               + this.height;
   }

   @Override
   public void mouseClicked(double mouseX, double mouseY, int button) {
      if (this.isMouseOverHeader(mouseX, mouseY)
         && button == InputConstants.MOUSE_BUTTON_RIGHT) {
         this.setExpanded(
            !this.expanded
         );
      }

      if (this.expanded) {
         for (GuiElement child : this.children) {
            child.mouseClicked(mouseX, mouseY, button);
         }
      }
   }

   public boolean registerChild(GuiElement child) {
      return this.getRegistry()
         .add(child);
   }

   @Override
   public void mouseReleased(double mouseX, double mouseY, int button) {
      if (this.expanded) {
         for (GuiElement child : this.children) {
            child.mouseReleased(mouseX, mouseY, button);
         }
      }
   }

   @Override
   public void mouseScrolled(double mouseX, double mouseY, double scrollAmount) {
      if (this.expanded) {
         if (this.isMouseOver(mouseX, mouseY)
            && !this.heightLimitDisabled) {
            this.scrollOffset = this.scrollOffset
               + (int)(scrollAmount * 20.0D);
         }

         for (GuiElement child : this.children) {
            child.mouseScrolled(mouseX, mouseY, scrollAmount);
         }
      }
   }

   @Override
   public void charTyped(char character) {
      if (this.expanded) {
         for (GuiElement child : this.children) {
            child.charTyped(character);
         }
      }
   }

   protected Color applyHeaderAlpha(Color color) {
      if (this.clickGuiStyle != ClickGuiStyle.DEFAULT) {
         return color;
      }

      float alphaFactor = this.headerAlphaAnimation
               .getValue()
            * 0.5F
         + 0.5F;
      return ColorUtils.withAlpha(
         color,
         color.getAlpha()
            / 255.0F
            * alphaFactor
      );
   }

   public boolean isMouseOverHeader(double mouseX, double mouseY) {
      return mouseX >= this.x
         && mouseX
            <= this.x
               + this.getWidth()
         && mouseY >= this.y
         && mouseY
            <= this.y
               + this.getHeaderHeight();
   }

}
