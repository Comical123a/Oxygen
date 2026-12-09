package dev.oxygen.client.gui.panels;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.NamedFeature;
import dev.oxygen.client.gui.ClickGuiStyle;
import dev.oxygen.client.gui.GuiElement;
import dev.oxygen.client.render.FontRenderer;
import dev.oxygen.client.gui.components.ModuleComponent;
import dev.oxygen.client.render.TextUtils;
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;

import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.components.EditBox;

public class ModuleCategoryPanel extends Panel implements ClientAccess {
   public ModuleCategory category;

   private void populateModules() {
      List<Module> modules = (List<Module>)ClientContext.moduleRegistry.getRegistry();
      modules.stream()
         .filter(module -> module.getCategory() == this.category)
         .sorted(Comparator.comparing(NamedFeature::getName))
         .forEach(module -> {
            ModuleComponent component = this.createModuleComponent(module);
            this.children.add(component);
         });
   }

   protected ModuleComponent createModuleComponent(Module module) {
      return new ModuleComponent(module, this, 0);
   }

   public ModuleCategoryPanel(ModuleCategory category) {
      this(category, 92, ClickGuiStyle.DEFAULT);
   }

   public ModuleCategoryPanel(ModuleCategory category, int baseWidth, ClickGuiStyle clickGuiStyle) {
      super(FontRenderer.capitalize(category.getName()), baseWidth, clickGuiStyle);
      this.category = category;
      this.populateModules();
   }

   @Override
   public ModuleCategory getCategory() {
      return this.category;
   }

   @Override
   public void init() {
      this.updateLayout();
      super.init();
   }

   @Override
   protected boolean isChildVisible(GuiElement child) {
      EditBox searchBox = ClientContext.getClickGui()
         .getSearchBox();
      if (searchBox == null) {
         return true;
      }

      if (child instanceof ModuleComponent moduleComponent && !searchBox.getValue().isEmpty()) {
         for (String alias : moduleComponent.getModule()
            .getAliases()) {
            if (TextUtils.containsIgnoreCase(alias, TextUtils.normalizeKeyboardLayout(searchBox.getValue()))) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

}
