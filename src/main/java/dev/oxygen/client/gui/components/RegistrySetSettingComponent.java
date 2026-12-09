package dev.oxygen.client.gui.components;

import dev.oxygen.client.render.FontRenderer;
import dev.oxygen.client.render.GuiDrawUtils;

import dev.oxygen.client.gui.components.SettingComponent;
import dev.oxygen.client.gui.components.ModuleComponent;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.gui.panels.Panel;
import dev.oxygen.client.gui.registry.EntityTypeSelectScreen;
import dev.oxygen.client.gui.registry.RegistrySetScreen;
import dev.oxygen.client.settings.RegistrySetSetting;
import dev.oxygen.client.settings.Setting;

import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

public class RegistrySetSettingComponent<E> extends SettingComponent<java.util.Set<E>> {

   private final RegistrySetSetting<E> registrySetting;

   public RegistrySetSettingComponent(Panel panel, ModuleComponent moduleComponent, RegistrySetSetting<E> setting) {
      super(panel, moduleComponent, setting);
      this.registrySetting = setting;
   }

   @Override
   public void render(PoseStack poseStack, double mouseX, double mouseY) {
      if (!this.isUnavailable()) {
         super.render(poseStack, mouseX, mouseY);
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
         String settingName = this.setting.getName();
         String selectionCount = "[%d]"
            .formatted((this.setting.getValue()).size());
         float textY = this.panel
               .getY()
            + this.getTextYOffset()
            - this.getHoverAnimationValue()
            + this.yOffset;
         FontRenderer.INSTANCE
            .drawWithShadow(
               poseStack,
               settingName,
               this.panel
                     .getX()
                  + 4,
               textY,
               this.getUiModule().textColorSetting.getValue()
            );
         FontRenderer.INSTANCE
            .drawWithShadow(
               poseStack,
               selectionCount,
               this.panel
                        .getX()
                     + this.panel
                        .getWidth()
                  - FontRenderer.INSTANCE
                     .getWidth(selectionCount)
                  - 2.5F,
               textY,
               this.getUiModule().textColorSetting.getValue()
            );
      }
   }

   @Override
   public void mouseClicked(double mouseX, double mouseY, int button) {
      if (!this.isUnavailable()) {
         super.mouseClicked(mouseX, mouseY, button);
         if (this.isMouseOver(mouseX, mouseY) && (isLeftButton(button) || isRightButton(button))) {
            if (this.registrySetting.getRegistry() == BuiltInRegistries.ENTITY_TYPE) {
               @SuppressWarnings("unchecked")
               RegistrySetSetting<EntityType<?>> entitySetting = (RegistrySetSetting<EntityType<?>>)(RegistrySetSetting<?>)this.registrySetting;
               new EntityTypeSelectScreen(ClientAccess.oxygenMinecraft.gui.screen(), entitySetting).open();
            } else {
               new RegistrySetScreen<>(
                     ClientAccess.oxygenMinecraft.gui.screen(),
                     this.registrySetting
                  )
                  .open();
            }
         }
      }
   }

}
