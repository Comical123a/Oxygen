package dev.oxygen.mixin;

import net.minecraft.network.chat.TextColor;

import dev.oxygen.client.render.TextColorSupplierAccess;
import dev.oxygen.client.render.DynamicColorStyle;
import java.util.function.Supplier;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Style.class)
public class StyleMixin implements DynamicColorStyle {
   @Unique
   @Override
   public Style oxygen$withColor(Supplier supplier) {
      Style style = (Style)(Object)this;
      TextColor color = style.getColor();
      if (color != null) {
         ((TextColorSupplierAccess)(Object)color).setSupplier(supplier);
      }

      return style;
   }
}
