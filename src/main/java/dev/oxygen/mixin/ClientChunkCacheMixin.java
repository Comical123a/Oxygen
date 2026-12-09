package dev.oxygen.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.events.ClientChunkCacheReplaceWithPacketDataEvent;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientChunkCache.class)
public class ClientChunkCacheMixin {

   @Inject(
      method = "replaceWithPacketData",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;onChunkLoaded(Lnet/minecraft/world/level/ChunkPos;)V", shift = Shift.BEFORE)
   )
   private void postChunkPacketDataEvent(
      int chunkX, int chunkZ, ClientboundLevelChunkPacketData packetData, CallbackInfoReturnable<LevelChunk> callback, @Local LevelChunk chunk
   ) {
      ClientAccess.eventBus
         .post(
            new ClientChunkCacheReplaceWithPacketDataEvent(chunk)
         );
   }
}
