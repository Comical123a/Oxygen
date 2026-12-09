package dev.oxygen.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiGraphicsExtractor.class)
public interface GuiGraphicsAccessor {
   @Accessor("hoveredTextStyle")
   void oxygen$hoverStyle(Style hoveredTextStyle);

   @Accessor("clickableTextStyle")
   void oxygen$clickStyle(Style clickableTextStyle);

   @Accessor("mouseX")
   int oxygen$mouseX();

   @Accessor("mouseY")
   int oxygen$mouseY();
}
