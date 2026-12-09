package dev.oxygen.mixin;

import dev.oxygen.client.utils.network.ImportantPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ServerboundUseItemOnPacket.class)
public class ServerboundUseItemOnPacketMixin implements ImportantPacket {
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
