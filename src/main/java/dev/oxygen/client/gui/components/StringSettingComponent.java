package dev.oxygen.client.gui.components;

import com.mojang.blaze3d.platform.InputConstants;

import dev.oxygen.client.gui.CursorType;
import dev.oxygen.client.render.FontRenderer;
import dev.oxygen.client.render.GuiDrawUtils;

import dev.oxygen.client.gui.CloseState;
import dev.oxygen.client.gui.components.SettingComponent;
import dev.oxygen.client.utils.ElapsedTimer;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.gui.panels.Panel;
import dev.oxygen.client.gui.screens.ClientScreen;
import dev.oxygen.client.settings.Setting;
import dev.oxygen.client.settings.StringSetting;

import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.regex.Matcher;
import net.minecraft.util.Mth;

public class StringSettingComponent extends SettingComponent<String> {
   private final ElapsedTimer cursorBlinkTimer = new ElapsedTimer();
   private boolean cursorVisible = false;
   private String editingText;
   private int cursorIndex = 0;

   public String getCursorMarker() {
      if (this.cursorBlinkTimer
         .hasElapsed(500L)) {
         this.cursorVisible = !this.cursorVisible;
         this.cursorBlinkTimer
            .reset();
      }

      return this.cursorVisible ? "_" : "";
   }

   @Override
   public void keyPressed(int key) {
      if (this.isUnavailable() || !this.editing) {
         return;
      }
      ClientContext.getClickGui()
         .suppressEscapeClose();
      switch (key) {
         case InputConstants.KEY_V:
            if (InputConstants.isKeyDown(InputConstants.KEY_LCONTROL)
               || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL)) {
               this.editingText = new StringBuilder(
                     this.editingText
                  )
                  .insert(
                     this.cursorIndex,
                     ClientAccess.oxygenMinecraft.keyboardHandler.getClipboard()
                  )
                  .toString();
            }
            break;
         case InputConstants.KEY_ESCAPE:
            this.editing = false;
            ClientAccess.oxygenMinecraft.textInputManager().stopTextInput(this);
            if (this.getClickGui().getEditingSetting() == this) {
               this.getClickGui().setEditingSetting(null);
            }
            break;
         case InputConstants.KEY_RETURN:
            this.editing = false;
            ClientAccess.oxygenMinecraft.textInputManager().stopTextInput(this);
            this.setting
               .setValue(
                  this.editingText
               );
            this.cursorIndex = this.editingText
               .length();
            if (this.getClickGui().getEditingSetting() == this) {
               this.getClickGui().setEditingSetting(null);
            }
            break;
         case InputConstants.KEY_BACKSPACE:
            if (this.editingText.length() == 0
               || this.cursorIndex == 0) {
               return;
            }

            int deletionIndex = this.cursorIndex - 1;
            if (this.cursorIndex
               == this.editingText.length()) {
               this.editingText = this.editingText
                  .substring(0, this.editingText.length() - 1);
            } else if (deletionIndex >= 0
               && deletionIndex <= this.editingText.length()) {
               this.editingText = new StringBuilder(
                     this.editingText
                  )
                  .deleteCharAt(deletionIndex)
                  .toString();
            }

            this.cursorIndex--;
            break;
         case InputConstants.KEY_RIGHT:
            if (this.cursorIndex
               < this.editingText.length()) {
               this.cursorIndex++;
            }
            break;
         case InputConstants.KEY_LEFT:
            if (this.cursorIndex > 0) {
               this.cursorIndex--;
            }
      }
   }

   public String getText() {
      return this.editing
         ? this.editingText
         : this.setting.getValue();
   }

   public StringSettingComponent(Panel panel, CloseState closeState, Setting<String> setting) {
      super(panel, closeState, (StringSetting)setting);
   }

   public void beginEditing() {
      if (!this.editing) {
         this.editing = true;
         this.editingText = this.setting
            .getValue();
         ClientAccess.oxygenMinecraft.textInputManager().startTextInput(this);
      }
   }

   @Override
   public void render(PoseStack poseStack, double mouseX, double mouseY) {
      if (this.isUnavailable()) {
         if (this.editing) {
            ClientAccess.oxygenMinecraft.textInputManager().stopTextInput(this);
         }

         if (this.editing
            && this.getClickGui()
                  .getEditingSetting()
               == this) {
            this.getClickGui()
               .setEditingSetting(null);
         }

         this.editing = false;
         return;
      }

      super.render(poseStack, mouseX, mouseY);
      if (this.hovered) {
         ClientScreen.cursor = CursorType.INPUT;
      }

      GuiDrawUtils.fillRect(
         poseStack,
         this.panel
               .getX()
            + this.getHorizontalPadding(),
         this.panel
                  .getY()
               + this.yOffset
            + 0.5F,
         this.panel
               .getX()
            + this.panel
               .getWidth()
            - 1,
         this.panel
                  .getY()
               + this.yOffset
               + this.getHeight()
            - 0.5F,
         this.panel.getAccentColor()
      );
      if (this.editingText != null) {
         this.cursorIndex = Mth.clamp(
            this.cursorIndex,
            0,
            this.editingText.length()
         );
      }

      if (this.editing) {
         poseStack.pushPose();
         String cursorMarker = this.getCursorMarker();
         float caretWidth = FontRenderer.INSTANCE
            .getWidth(
               this.editingText.substring(0, this.cursorIndex) + "_"
            );
         if (caretWidth
            > this.getPanel()
                  .getWidth()
               - this.getHorizontalPadding()
                  * (
                     2
                  )) {
            poseStack.translate(
               this.getPanel()
                        .getWidth()
                     - this.getHorizontalPadding()
                        * (
                           2
                        )
                  - caretWidth,
               0.0F,
               0.0F
            );
         }

         if (!this.editingText.isEmpty()) {
            FontRenderer.INSTANCE
               .drawWithShadow(
                  poseStack,
                  this.editingText,
                  this.panel
                        .getX()
                     + (
                        4
                     ),
                  this.panel
                        .getY()
                     + this.getTextYOffset()
                     - this.getHoverAnimationValue()
                     + this.yOffset,
                  this.getUiModule()
                     .textColorSetting
                     .getValue()
               );
         }

         if (!cursorMarker.isBlank()) {
            FontRenderer.INSTANCE
               .drawWithShadow(
                  poseStack,
                  cursorMarker,
                  this.panel
                           .getX()
                        + (
                           4
                        )
                     + FontRenderer.INSTANCE
                        .getWidth(
                           this.editingText
                              .substring(0, this.cursorIndex)
                        ),
                  this.panel
                        .getY()
                     + this.getTextYOffset()
                     - this.getHoverAnimationValue()
                     + this.yOffset,
                  this.getUiModule()
                     .textColorSetting
                     .getValue()
               );
         }

         poseStack.popPose();
      } else {
         String labelText = this.getDisplayText();
         this.renderWithTextScroll(
            poseStack,
            labelText,
            () -> FontRenderer.INSTANCE
               .drawWithShadow(
                  poseStack,
                  this.getDisplayText(),
                  this.panel
                        .getX()
                     + (
                        4
                     ),
                  this.panel
                        .getY()
                     + this.getTextYOffset()
                     - this.getHoverAnimationValue()
                     + this.yOffset,
                  this.getUiModule()
                     .textColorSetting
                     .getValue()
               )
         );
      }
   }

   private String getDisplayText() {
      String name = this.setting.getName();
      String value = this.setting.getValue();
      return "\u0001: \u0001"
         .replaceFirst("\u0001", Matcher.quoteReplacement(String.valueOf(name)))
         .replaceFirst("\u0001", Matcher.quoteReplacement(String.valueOf(value)));
   }

   @Override
   public void mouseClicked(double mouseX, double mouseY, int button) {
      if (this.isUnavailable()) {
         if (this.editing) {
            ClientAccess.oxygenMinecraft.textInputManager().stopTextInput(this);
         }

         this.editing = false;
         return;
      }

      super.mouseClicked(mouseX, mouseY, button);
      if (this.isMouseOver(mouseX, mouseY) && isLeftButton(button)) {
         this.editing = !this.editing;
         if (this.editing) {
            if (this.getClickGui()
                     .getEditingSetting()
                  != null
               && this.getClickGui()
                     .getEditingSetting()
                  != this) {
               this.getClickGui()
                  .getEditingSetting()
                  .editing = false;
            }

            this.getClickGui()
               .setEditingSetting(this);
         } else {
            ClientAccess.oxygenMinecraft.textInputManager().stopTextInput(this);
            if (this.getClickGui()
                  .getEditingSetting()
               == this) {
               this.getClickGui()
                  .setEditingSetting(null);
            }
         }

         this.editingText = this.setting
            .getValue();
         if (this.editingText != null
            && !this.editingText.isEmpty()) {
            this.cursorIndex = this.editingText
               .length();
         }
      }
   }

   @Override
   public void charTyped(char character) {
      this.charTyped(String.valueOf(character));
   }

   public void charTyped(String characters) {
      if (!this.isUnavailable() && this.editing) {
         this.editingText = new StringBuilder(
               this.editingText
            )
            .insert(this.cursorIndex, characters)
            .toString();
         this.cursorIndex += characters.length();
      }
   }

}
