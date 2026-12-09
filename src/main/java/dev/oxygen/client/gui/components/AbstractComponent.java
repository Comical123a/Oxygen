package dev.oxygen.client.gui.components;

import dev.oxygen.client.gui.GuiElement;
import dev.oxygen.client.gui.components.ComponentFlag;
import dev.oxygen.client.gui.CursorType;
import dev.oxygen.client.utils.FloatAnimation;
import dev.oxygen.client.audio.SoundClip;
import dev.oxygen.client.utils.collections.NamedIdentifier;
import dev.oxygen.client.gui.components.ModuleComponent;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.gui.panels.Panel;
import dev.oxygen.client.gui.screens.ClientScreen;
import dev.oxygen.client.modules.PermanentModule;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;

public abstract class AbstractComponent implements ClientAccess, GuiElement {
   protected final FloatAnimation hoverAnimation = new FloatAnimation();
   protected final Panel panel;
   protected int yOffset;
   protected int flags;
   protected boolean hovered = false;

   @Override
   public int getYOffset() {
      return this.yOffset;
   }

   @Override
   public void setYOffset(int yOffset) {
      this.yOffset = yOffset;
   }

   protected boolean isLeftClickEligible() {
      return !(this instanceof ModuleComponent component)
         || !(component.getModule() instanceof PermanentModule);
   }

   /**
    * 26.3 uses SDL mouse buttons: left is 1, middle is 2, right is 3. The old GLFW
    * values (0/1) silently swapped left and right clicks in the ClickGUI.
    */
   protected static boolean isLeftButton(int button) {
      return button == InputConstants.MOUSE_BUTTON_LEFT;
   }

   protected static boolean isRightButton(int button) {
      return button == InputConstants.MOUSE_BUTTON_RIGHT;
   }

   protected int getHorizontalPadding() {
      return this.hasFlag(ComponentFlag.PADDING_SHIFT) ? 2 : 1;
   }

   public Panel getPanel() {
      return this.panel;
   }

   protected float getHoverAnimationValue() {
      return this.hoverAnimation.getValue();
   }

   protected float clampYToPanel(float yCoordinate) {
      return Mth.clamp(
         yCoordinate,
         this.panel.getY() + this.panel.getHeaderHeight() - 2,
         this.panel.getY() + this.panel.getHeight()
      );
   }

   public AbstractComponent(Panel panel) {
      this(panel, 0);
   }

   public AbstractComponent(Panel panel, int yOffset) {
      this.panel = panel;
      this.yOffset = yOffset;
   }

   public boolean hasFlag(ComponentFlag flag) {
      return (this.flags & flag.getMask()) == flag.getMask();
   }

   public void addFlags(ComponentFlag... flagsToAdd) {
      for (ComponentFlag flag : flagsToAdd) {
         this.flags |= flag.getMask();
      }
   }

   @Override
   public void render(PoseStack stack, double mouseX, double mouseY) {
      if (this.isMouseOver(mouseX, mouseY)) {
         if (!this.hovered
            && this.getUiModule().hoverSetting.getValue()
            && !this.hasFlag(ComponentFlag.SILENT)
            && !this.hasFlag(ComponentFlag.SILENT_HOVER)) {
            SoundClip hoverSound = ClientContext.soundManager
               .getSound(
                  this.getUiModule()
                     .hoverSoundSetting
                     .getValue()
               );
            if (hoverSound != null) {
               hoverSound.play(
                  this.getUiModule()
                     .hoverVolumeSetting
                     .getValue()
               );
            }
         }

         this.hovered = true;
         ClientContext.getClickGui()
            .markHovered();
         ClientScreen.cursor = CursorType.POINTER;
      } else {
         this.hovered = false;
      }

      this.hoverAnimation
         .setTarget(
            this.isMouseOver(mouseX, mouseY), 65L
         );
      GuiElement.super.render(stack, mouseX, mouseY);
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
                  + this.getHeight()
                  + this.yOffset
            );
   }

   @Override
   public void mouseClicked(double mouseX, double mouseY, int button) {
      if (this.isMouseOver(mouseX, mouseY)
         && !this.hasFlag(ComponentFlag.SILENT)) {
         if (isLeftButton(button) && this.isLeftClickEligible()) {
            if (this.getUiModule()
               .leftClickSetting
               .getValue()) {
               SoundClip leftClickSound = ClientContext.soundManager
                  .getSound(
                     this.getUiModule()
                        .leftClickSoundSetting
                        .getValue()
                  );
               if (leftClickSound != null) {
                  leftClickSound.play(
                     this.getUiModule()
                        .leftClickVolumeSetting
                        .getValue()
                  );
               }
            }
         } else if (isRightButton(button)
            && this.getUiModule()
               .rightClickSetting
               .getValue()) {
            SoundClip rightClickSound = ClientContext.soundManager
               .getSound(
                  this.getUiModule()
                     .rightClickSoundSetting
                     .getValue()
               );
            if (rightClickSound != null) {
               rightClickSound.play(
                  this.getUiModule()
                     .rightClickVolumeSetting
                     .getValue()
               );
            }
         }
      }
   }

}
