package dev.oxygen.client.gui.components;

import dev.oxygen.client.render.GuiDrawUtils;
import dev.oxygen.client.utils.InterpolatedFloat;
import dev.oxygen.client.gui.ClickGuiStyle;
import dev.oxygen.client.gui.ClickGuiTheme;
import dev.oxygen.client.gui.CloseState;
import dev.oxygen.client.gui.components.RegistrySetSettingComponent;
import dev.oxygen.client.gui.components.ComponentFlag;
import dev.oxygen.client.gui.components.SettingComponent;
import dev.oxygen.client.config.ModulePresetCodec;
import dev.oxygen.client.gui.components.EnumSettingComponent;
import dev.oxygen.client.utils.FloatAnimation;
import dev.oxygen.client.utils.ClampedInterpolatedFloat;
import dev.oxygen.client.gui.components.ColorSettingComponent;
import dev.oxygen.client.render.ColorUtils;
import dev.oxygen.client.gui.GuiElement;
import dev.oxygen.client.render.FontRenderer;
import dev.oxygen.client.gui.components.AbstractComponent;
import dev.oxygen.client.gui.ScissorStack;
import dev.oxygen.client.gui.components.NumericSettingComponent;
import dev.oxygen.client.gui.components.StringSettingComponent;
import dev.oxygen.client.utils.collections.NamedIdentifier;
import dev.oxygen.client.utils.KeyUtils;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.gui.panels.Panel;
import dev.oxygen.client.modules.HudWidgetModule;
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.PermanentModule;
import dev.oxygen.client.modules.client.FontsModule;
import dev.oxygen.client.modules.client.UIModule;
import dev.oxygen.client.settings.RegistrySetSetting;
import dev.oxygen.client.settings.Setting;

import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

public class ModuleComponent extends AbstractComponent implements CloseState {
   public final ArrayList<GuiElement> children = new ArrayList<>();
   public final InterpolatedFloat heightAnimation = new InterpolatedFloat(
      () -> this.getUiModule().animSpeedSetting.getValue()
         * 2.0F,
      true
   );
   private final ClampedInterpolatedFloat enabledAnimation = new ClampedInterpolatedFloat(
      () -> 2.0F
         * UIModule.INSTANCE.animSpeedSetting.getValue(),
      true
   );
   private final FloatAnimation searchHighlightAnimation = new FloatAnimation();
   protected final Module module;
   private int searchHighlightCycle = 0;
   private boolean copyShortcutHovered;
   private boolean requestedOpen;
   public float animatedHeight;

   @Override
   public void setYOffset(int yOffset) {
      this.yOffset = yOffset;
      int childY = this.yOffset
         + this.getBaseHeight();
      if (this.requestedOpen) {
         for (GuiElement child : this.children) {
            child.setYOffset(childY);
            childY += child.getHeight();
         }
      }
   }

   @Override
   public int getHeight() {
      return (int)this.animatedHeight;
   }

   public void setOpen(boolean open) {
      this.requestedOpen = open;
      ClientContext.getClickGui()
         .onModuleExpansionChanged(this.module, open);
   }

   public void startSearchHighlight() {
      this.searchHighlightAnimation
         .setValue(
            0.0F
         );
      this.searchHighlightAnimation
         .setTarget(
            1.0F,
            150L
         );
      this.searchHighlightCycle = 1;
   }

   public Module getModule() {
      return this.module;
   }

   @Override
   public void keyPressed(int keyCode) {
      this.handleCopyShortcut(keyCode);
      this.children
         .forEach(child -> child.keyPressed(keyCode));
   }

   public void toggleOpen() {
      this.setOpen(
         !this.requestedOpen
      );
      if (this.requestedOpen
         && !ClientContext.getClickGui()
            .openModuleComponents
            .contains(this)) {
         ClientContext.getClickGui()
            .openModuleComponents
            .add(this);
      }

      this.panel
         .updateLayout();
   }

   private int calculateTargetHeight() {
      int height = this.getBaseHeight();
      if (this.requestedOpen) {
         for (GuiElement child : this.children) {
            height += child.getHeight();
         }
      }

      return height;
   }

   private void handleCopyShortcut(int keyCode) {
      if (this.copyShortcutHovered
         && KeyUtils.isControlDown()
         && keyCode
            == 67) {
         ModulePresetCodec codec = ClientContext.configurationManager
            .getModulePresetCodec();
         String encodedModule = codec.encode(this.module);
         ClientAccess.oxygenMinecraft.keyboardHandler.setClipboard(encodedModule);
      }
   }

   public ModuleComponent(Module module, Panel panel, int yOffset) {
      super(panel, yOffset);
      this.module = module;
      int childY = this.yOffset
         + this.getBaseHeight();

      for (Object entry : module.getSettings()) {
         Setting<?> setting = (Setting<?>)entry;
         SettingComponent<?> component = this.createSettingComponent(panel, setting);
         if (component != null) {
            component.setYOffset(childY);
            component.addFlags(new ComponentFlag[]{ComponentFlag.PADDING_SHIFT});
            this.children.add(component);
         }

         childY += 11;
      }

      if (!(module instanceof HudWidgetModule) && !(module instanceof PermanentModule)) {
         this.children.add(new KeybindComponent(childY, this));
      }

      this.heightAnimation
         .setValue(
            this.calculateTargetHeight()
         );
   }

   @Override
   public boolean equals(Object other) {
      if (this == other) {
         return true;
      }
      if (other == null || this.getClass() != other.getClass()) {
         return false;
      }
      ModuleComponent component = (ModuleComponent)other;
      return Objects.equals(this.module, component.module);
   }

   @Override
   public int hashCode() {
      return Objects.hashCode(this.module);
   }

   @Override
   public void init() {
      for (GuiElement child : this.children) {
         child.init();
      }
   }

   @Override
   public boolean isClosed() {
      return !(this.animatedHeight > this.getBaseHeight() + 1) && !this.requestedOpen;
   }

   private void renderStyledRow(
      PoseStack poseStack, ClickGuiStyle style, float enabledProgress, int baseHeight
   ) {
      float left = this.panel.getX() + 1.0F;
      float right = this.panel.getX() + this.panel.getWidth() - 1.0F;
      float top = this.panel.getY() + this.yOffset + 0.5F;
      float bottom = this.panel.getY() + this.yOffset + baseHeight - 0.5F;
      Color accent = this.panel.getAccentColor();
      Color rowColor = style == ClickGuiStyle.METEOR
         ? ClickGuiTheme.METEOR_ROW
         : ClickGuiTheme.CUSTOM_ROW;
      GuiDrawUtils.fillRect(poseStack, left, top, right, bottom, rowColor);
      float hover = this.getHoverAnimationValue();
      if (hover > 0.01F) {
         GuiDrawUtils.fillRect(
            poseStack,
            left,
            top,
            right,
            bottom,
            ColorUtils.withAlpha(Color.white, 0.035F * hover)
         );
      }

      if (enabledProgress > 0.01F) {
         if (style == ClickGuiStyle.METEOR) {
            GuiDrawUtils.fillRect(
               poseStack,
               left,
               top,
               right,
               bottom,
               ColorUtils.withAlpha(accent, 0.82F * enabledProgress)
            );
         } else {
            GuiDrawUtils.fillRect(
               poseStack,
               left,
               top,
               right,
               bottom,
               ColorUtils.withAlpha(accent, 0.18F * enabledProgress)
            );
            GuiDrawUtils.fillRect(
               poseStack,
               left,
               top,
               left + 3.0F,
               bottom,
               ColorUtils.withAlpha(accent, enabledProgress)
            );
         }
      }
   }

   private void renderCustomToggle(PoseStack poseStack, float enabledProgress, int baseHeight) {
      Color accent = this.panel.getAccentColor();
      float trackRight = this.panel.getX() + this.panel.getWidth() - 8.0F;
      float trackLeft = trackRight - 13.0F;
      float trackTop = this.panel.getY() + this.yOffset + baseHeight / 2.0F - 3.0F;
      float trackBottom = trackTop + 6.0F;
      Color trackColor = ColorUtils.blend(
         new Color(74, 78, 94, 210), accent, enabledProgress
      );
      GuiDrawUtils.fillRect(
         poseStack, trackLeft, trackTop, trackRight, trackBottom, trackColor
      );
      float knobLeft = trackLeft + 1.0F + 8.0F * enabledProgress;
      GuiDrawUtils.fillRect(
         poseStack,
         knobLeft,
         trackTop - 1.0F,
         knobLeft + 4.0F,
         trackBottom + 1.0F,
         Color.white
      );
   }

   private void renderButtonBackground(PoseStack poseStack, float enabledProgress) {
      if (this.getUiModule().elementGradientSetting.getValue()
         )
       {
         Color buttonColor = this.getUiModule()
            .buttonSetting
            .getValue();
         buttonColor = ColorUtils.withAlpha(
            buttonColor,
            buttonColor.getAlpha()
               / 255.0F
               * 0.1F
         );
         GuiDrawUtils.fillVerticalGradient(
            poseStack,
            this.panel
                  .getX()
               + 1,
            this.panel
                     .getY()
                  + this.yOffset
               + 0.5F,
            (
                  this.panel
                        .getWidth()
                     - (2)
               )
               * enabledProgress,
            this.getBaseHeight()
               - 0.5F,
            buttonColor.hashCode(),
            ColorUtils.toArgb(buttonColor, 0)
         );
      } else {
         float right = this.panel
                  .getX()
               + this.panel
                  .getWidth()
            - 1.0F;
         GuiDrawUtils.fillRect(
            poseStack,
            Math.min(
               this.panel
                        .getX()
                     + 1
                  + this.panel
                        .getWidth()
                     * enabledProgress,
               right
            ),
            this.panel
                     .getY()
                  + this.yOffset
               + 0.5F,
            right,
            this.panel
                     .getY()
                  + this.yOffset
                  + this.getBaseHeight()
               - 0.5F,
            this.getUiModule().buttonSetting.getValue()
         );
      }
   }

   @Nullable
   private SettingComponent<?> createSettingComponent(
      Panel panel, Setting<?> setting
   ) {
      return switch (setting) {
         case RegistrySetSetting<?> value -> new RegistrySetSettingComponent<>(panel, this, value);
         case dev.oxygen.client.settings.BooleanSetting value -> new BooleanSettingComponent(panel, this, value);
         case dev.oxygen.client.settings.NumberSetting<?> value -> new NumericSettingComponent<>(panel, this, value);
         case dev.oxygen.client.settings.ColorSetting value -> new ColorSettingComponent(panel, this, value);
         case dev.oxygen.client.settings.StringSetting value -> new StringSettingComponent(panel, this, value);
         case dev.oxygen.client.settings.EnumSetting<?> value -> new EnumSettingComponent<>(panel, this, value);
         case dev.oxygen.client.settings.IdentifierSetting value -> new SoundSettingComponent(panel, this, value);
         default -> null;
      };
   }

   @Override
   public void render(PoseStack poseStack, double mouseX, double mouseY) {
      super.render(poseStack, mouseX, mouseY);
      this.enabledAnimation
         .setTarget(this.module.isToggled());
      if (this.module instanceof UIModule) {
         this.enabledAnimation
            .setValue(true);
      }

      ClickGuiStyle style = this.panel.getClickGuiStyle();
      boolean styled = style != ClickGuiStyle.DEFAULT;
      float enabledProgress = this.enabledAnimation
         .updateAndGet();
      float hoverOffset = styled ? 0.0F : this.getHoverAnimationValue();
      int baseHeight = this.getBaseHeight();
      if (styled) {
         this.renderStyledRow(poseStack, style, enabledProgress, baseHeight);
      } else {
         boolean gradientEnabled = this.getUiModule()
            .elementGradientSetting
            .getValue();
         if (this.module.isToggled()
            || enabledProgress > 0.01D) {
            GuiDrawUtils.fillRect(
               poseStack,
               this.panel
                     .getX()
                  + 1.0F,
               this.panel
                        .getY()
                     + this.yOffset
                  + 0.5F,
               this.panel
                     .getX()
                  + (
                        this.panel
                              .getWidth()
                           - 1.0F
                     )
                     * enabledProgress,
               this.panel
                        .getY()
                     + this.yOffset
                     + baseHeight
                  - 0.5F,
               this.getUiModule().enabledSetting.getValue()
            );
         }

         if (gradientEnabled) {
            this.renderButtonBackground(poseStack, 1.0F);
         } else if (enabledProgress
            < 1.0F) {
            this.renderButtonBackground(poseStack, enabledProgress);
         }
      }

      if (this.searchHighlightCycle > 0) {
         float highlightProgress = this.searchHighlightAnimation
            .getValue();
         GuiDrawUtils.fillRect(
            poseStack,
            this.panel
                  .getX()
               + 1.0F,
            this.panel
                     .getY()
                  + this.yOffset
               + 0.5F,
            this.panel
                     .getX()
                  + this.panel
                     .getWidth()
               - 1.0F,
            this.panel
                     .getY()
                  + this.yOffset
                  + baseHeight
               - 0.5F,
            ColorUtils.packArgb(
               1.0F,
               0.0F,
               0.0F,
               highlightProgress
            )
         );
         if (highlightProgress
               == 1.0F
            || highlightProgress == 0.0F) {
            this.searchHighlightAnimation
               .setTarget(
                  (
                        highlightProgress
                           + 1.0F
                     )
                     % 2.0F,
                  150L
               );
         }

         if (highlightProgress == 0.0F) {
            this.searchHighlightCycle = (
                  this.searchHighlightCycle + 1
               )
               % 4;
         }
      }

      Color moduleTextColor = styled
         ? this.module.isToggled()
            ? Color.white
            : style == ClickGuiStyle.METEOR
               ? ClickGuiTheme.METEOR_TEXT
               : ClickGuiTheme.CUSTOM_TEXT
         : this.module.isToggled()
            ? this.getUiModule()
               .enabledColorSetting
               .getValue()
            : this.getUiModule().textColorSetting.getValue();
      FontRenderer.INSTANCE
         .drawWithShadow(
            poseStack,
            this.module.getName(),
            this.panel
                  .getX()
               + (3),
            this.panel
                  .getY()
               + this.getTextYOffset()
               - hoverOffset
               + this.yOffset,
            moduleTextColor
         );
      if (this.getUiModule().gearSetting.getValue()
         && !this.children.isEmpty()) {
         String expandIndicator = this.requestedOpen ? "-" : "+";
         float indicatorInset = style == ClickGuiStyle.CUSTOM ? 26.0F : 4.0F;
         Color indicatorColor = styled
            ? this.module.isToggled()
               ? Color.white
               : style == ClickGuiStyle.METEOR
                  ? ClickGuiTheme.METEOR_MUTED_TEXT
                  : ClickGuiTheme.CUSTOM_TEXT
            : this.getUiModule().textColorSetting.getValue();
         FontRenderer.INSTANCE
            .drawWithShadow(
               poseStack,
               expandIndicator,
               this.panel
                        .getX()
                     + this.panel
                        .getWidth()
                     - indicatorInset
                  - FontRenderer.INSTANCE
                     .getWidth(expandIndicator),
               this.panel
                     .getY()
                  + this.getTextYOffset()
                  + this.yOffset,
               indicatorColor
            );
      }

      if (style == ClickGuiStyle.CUSTOM) {
         this.renderCustomToggle(poseStack, enabledProgress, baseHeight);
      }

      MutableComponent statusText = Component.empty();
      if (this.module.isWip()) {
         statusText.append("beta ");
      }

      if (this.getUiModule().bindsSetting.getValue()
         && this.module
               .getKeybind()
               .code()
            != -1) {
         String bindingName = this.module
            .getKeybind()
            .getDisplayName();
         statusText.append("[").append(bindingName.toUpperCase(Locale.ROOT)).append("]");
      }

      if (!statusText.getSiblings().isEmpty()) {
         float statusScale = FontsModule.INSTANCE.isToggled()
            ? 0.65F
            : 0.5F;
         float statusYOffset = FontsModule.INSTANCE.isToggled()
            ? 0.0F
            : 1.0F;
         FontRenderer.INSTANCE
            .drawWithShadow(
               poseStack,
               statusText,
               this.panel
                     .getX()
                  + FontRenderer.INSTANCE
                     .getWidth(
                        this.module.getName()
                     )
                  + 3.0F,
               this.panel
                     .getY()
                  + this.getTextYOffset()
                  - hoverOffset
                  + this.yOffset
                  + statusYOffset,
               statusScale,
               styled
                  ? this.module.isToggled()
                     ? ColorUtils.withAlpha(Color.white, 0.9F)
                     : style == ClickGuiStyle.METEOR
                        ? ClickGuiTheme.METEOR_MUTED_TEXT
                        : ClickGuiTheme.CUSTOM_TEXT
                  : this.getUiModule().textColorSetting.getValue()
            );
      }

      poseStack.pushPose();
      if (this.animatedHeight > baseHeight
         || this.requestedOpen) {
         GuiDrawUtils.flush();
         ScissorStack.pushIntersection(
            this.panel
               .getX(),
            this.panel
                  .getY()
               + this.yOffset
               + baseHeight,
            this.panel
                  .getWidth()
               - 1,
            (int)this.animatedHeight - baseHeight
         );

         for (GuiElement child : this.children) {
            child.render(poseStack, mouseX, mouseY);
         }

         GuiDrawUtils.flush();
         ScissorStack.pop();
      }

      poseStack.popPose();
      if (this.getUiModule().descriptionsSetting.getValue()
         && this.isMouseOver(mouseX, mouseY)) {
         ClientContext.getClickGui()
            .setTooltipText(
               this.module.getDescription()
            );
      }
   }

   @Override
   public boolean isOpen() {
      return this.requestedOpen;
   }

   @Override
   public void mouseClicked(double mouseX, double mouseY, int button) {
      super.mouseClicked(mouseX, mouseY, button);
      if (this.isMouseOver(mouseX, mouseY)
         && !ClientContext.getClickGui()
            .getSearchBox()
            .getValue()
            .isEmpty()) {
         this.startSearchHighlight();
      }

      if (this.isMouseOver(mouseX, mouseY)
         && isLeftButton(button)
         && this.isLeftClickEligible()) {
         this.module
            .toggle();
      }

      if (this.isMouseOver(mouseX, mouseY) && isRightButton(button)) {
         this.toggleOpen();
      }

      this.children
         .forEach(child -> child.mouseClicked(mouseX, mouseY, button));
   }

   @Override
   public boolean isMouseOver(double mouseX, double mouseY) {
      return mouseX
            > this.panel
               .getX()
         && mouseX
            < this.panel
                  .getX()
               + this.panel
                  .getWidth()
         && mouseY
            > this.clampYToPanel(
               this.panel
                     .getY()
                  + this.yOffset
            )
         && mouseY
            < this.clampYToPanel(
               this.panel
                     .getY()
                  + this.getBaseHeight()
                  + this.yOffset
            );
   }

   @Override
   public void update(double mouseX, double mouseY) {
      if (FontRenderer.INSTANCE
         .isFontLoading()) {
         this.heightAnimation
            .setValue(
               this.calculateTargetHeight()
            );
      } else {
         this.heightAnimation
            .setTarget(
               this.calculateTargetHeight()
            );
      }

      this.animatedHeight = this.heightAnimation
         .updateAndGet();
      this.copyShortcutHovered = super.isMouseOver(
         mouseX, mouseY
      );
      if (this.requestedOpen) {
         this.children
            .forEach(child -> child.update(mouseX, mouseY));
      }
   }

   @Override
   public void charTyped(char character) {
      this.children
         .forEach(child -> child.charTyped(character));
   }

   @Override
   public void mouseScrolled(double mouseX, double mouseY, double amount) {
      for (GuiElement child : this.children) {
         child.mouseScrolled(mouseX, mouseY, amount);
      }
   }

   @Override
   public void mouseReleased(double mouseX, double mouseY, int button) {
      this.children
         .forEach(child -> child.mouseReleased(mouseX, mouseY, button));
   }

}
