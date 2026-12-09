package dev.oxygen.client.modules.combat;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.utils.combat.ExtraBreakTarget;
import dev.oxygen.client.utils.ElapsedTimer;
import dev.oxygen.client.managers.ModuleRegistry;
import dev.oxygen.client.modules.player.SpeedMineModule;

import net.minecraft.core.BlockPos;

public final class AutoMineMiningTracker implements ClientAccess {
   private static SpeedMineModule speedMine;
   private final ElapsedTimer recentTimer = new ElapsedTimer();
   private BlockPos recentPosition;


   public BlockPos getCurrentPosition() {
      ExtraBreakTarget miningData = speedMine.getExtraBreakTarget();
      if (miningData == null) {
         return null;
      }

      return miningData.getPosition();
   }


   public boolean hasMiningActivity() {
      BlockPos recent = this.getRecentPosition();
      if (recent != null
         && !ClientAccess.oxygenMinecraft.level.isEmptyBlock(recent)) {
         return true;
      }

      return speedMine.getExtraBreakTarget() != null;
   }


   public BlockPos getRecentPosition() {
      return this.recentTimer.hasElapsed(200L)
         ? null
         : this.recentPosition;
   }

   AutoMineMiningTracker() {
   }

   static {
      speedMine = (SpeedMineModule)ClientContext.getModule(SpeedMineModule.class);
   }


   public void rememberPosition(BlockPos position) {
      this.recentPosition = position;

      this.recentTimer.reset();
   }


   public boolean hasRecentDelayElapsed(long delayMillis) {
      return this.recentTimer.hasElapsed(delayMillis);
   }

   public static void bindModules(ModuleRegistry registry) {
      speedMine = (SpeedMineModule)registry.getModule(SpeedMineModule.class);
   }
}
