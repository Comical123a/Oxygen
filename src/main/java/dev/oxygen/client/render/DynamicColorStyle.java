package dev.oxygen.client.render;

import java.util.function.Supplier;
import net.minecraft.network.chat.Style;

public interface DynamicColorStyle {
   Style oxygen$withColor(Supplier colorSupplier);
}
