package dev.oxygen.mixin;

import dev.oxygen.client.utils.network.ImportantPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ServerboundUseItemPacket.class)
public class ServerboundUseItemPacketMixin implements ImportantPacket {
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
