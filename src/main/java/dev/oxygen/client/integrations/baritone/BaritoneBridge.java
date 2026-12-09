package dev.oxygen.client.integrations.baritone;

import dev.oxygen.client.NamedFeature;

import net.minecraft.core.BlockPos;

public interface BaritoneBridge {
   void pathElytraTo(BlockPos position);

   void setGoal(BlockPos position);

   boolean isPathingOrCalculating();

   boolean isInSelection(BlockPos position);

   boolean isPauseRequested();

   BlockPos getGoalPosition();

   void pathTo(BlockPos position);

   void cancelPathing();

   boolean isAvailable();

   void requestPause(NamedFeature feature);

   void releasePause(NamedFeature feature);

   void pathForward();
}
