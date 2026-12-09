package dev.oxygen.client.modules.combat;

import net.minecraft.world.entity.player.Player;

public interface AntiPhasePlacementPlanner {
   AntiPhasePlacement findPlacement(Player target);
}
