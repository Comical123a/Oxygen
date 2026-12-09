package dev.oxygen.mixin;

import dev.oxygen.client.utils.network.ImportantPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ServerboundPlayerActionPacket.class)
public class ServerboundPlayerActionPacketMixin implements ImportantPacket {
   @Unique
   private boolean important;

   @Override
   public void oxygen$markImportant() {
      this.important = true;
   }

   @Override
   public boolean oxygen$isImportant() {
      return this.important;
   }
}
