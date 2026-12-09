package dev.oxygen.client.integrations;

import dev.oxygen.client.utils.network.PacketSender;

import dev.oxygen.client.ClientAccess;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.entity.player.Input;

public final class ProtocolCompatibility {
   private static final ProtocolVersionAccess NATIVE_VERSION = new ProtocolVersionAccess() {
      @Override
      public boolean olderEq_1_20_6() {
         return false;
      }

      @Override
      public boolean olderEq_1_21_4() {
         return false;
      }

      @Override
      public boolean olderEq_1_21_5() {
         return false;
      }
   };
   private static ProtocolVersionAccess targetVersion = NATIVE_VERSION;

   public static ProtocolVersionAccess getTargetVersion() {
      return targetVersion;
   }

   public static void setSneaking(boolean sneaking) {
      Input input = Minecraft.getInstance().player.input.keyPresses;
      input = new Input(input.forward(), input.backward(), input.left(), input.right(), input.jump(), sneaking, input.sprint());
      ServerboundPlayerInputPacket packet = new ServerboundPlayerInputPacket(input);
      PacketSender.send(packet);
   }

   public static void setTargetVersion(ProtocolVersionAccess version) {
      targetVersion = version == null ? NATIVE_VERSION : version;
   }
}
