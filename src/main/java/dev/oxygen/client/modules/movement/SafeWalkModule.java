package dev.oxygen.client.modules.movement;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.events.EventHandler;
import dev.oxygen.client.events.LocalPlayerTickEvent;
import dev.oxygen.client.events.PlayerIsStayingOnGroundSurfaceEvent;
import dev.oxygen.client.utils.entity.EntityUtils;
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.settings.BooleanSetting;
import dev.oxygen.client.settings.NumberSetting;
import dev.oxygen.client.settings.Setting;
import dev.oxygen.client.utils.ElapsedTimer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class SafeWalkModule extends Module {
    private final Setting<Boolean> sneakSetting;
    private final Setting<Integer> delaySetting;
    private final ElapsedTimer edgeDelayTimer;

    public SafeWalkModule() {
        super("SafeWalk", "Helps not to fall from blocks if you're bad.", ModuleCategory.MOVEMENT, new String[0]);
        BooleanSetting sneak = new BooleanSetting("Sneak", false);
        sneak.markVisibilityDependency();
        sneakSetting = add(sneak);

        NumberSetting<Integer> delay = new NumberSetting<>("Delay", 0, 0, 1000);
        delay.withUnit("ms");
        delaySetting = add(delay.dependsOn(sneakSetting));
        edgeDelayTimer = new ElapsedTimer();
    }

    @Override
    public void onDisable() {
        if (sneakSetting.getValue()) ClientAccess.oxygenMinecraft.options.keyShift.setDown(false);
    }

    @EventHandler
    private void onPlayerTick(LocalPlayerTickEvent event) {
        if (!sneakSetting.getValue()) return;


        BlockPos below = BlockPos.containing(ClientAccess.oxygenMinecraft.player.position().add(0.0, -0.1F, 0.0));
        BlockState block = ClientAccess.oxygenMinecraft.level.getBlockState(below);
        if (shouldSneakAtEdge(block)) {
            edgeDelayTimer.reset();
            ClientContext.inputOverrides.requestSneak(true);
        } else if (!edgeDelayTimer.hasElapsed((delaySetting.getValue()).longValue())) {
            ClientContext.inputOverrides.requestSneak(true);
        }
    }

    @EventHandler
    private void onGroundSurfaceQuery(PlayerIsStayingOnGroundSurfaceEvent event) {
        if (!ClientAccess.oxygenMinecraft.player.isSwimming()
                && !ClientAccess.oxygenMinecraft.player.isInLava()
                && !ClientAccess.oxygenMinecraft.player.isInWater()
                && !sneakSetting.getValue()) event.cancel();
    }

    private boolean shouldSneakAtEdge(BlockState block) {
        return EntityUtils.hasCollisionBelow(ClientAccess.oxygenMinecraft.player)
                && !ClientAccess.oxygenMinecraft.player.isInWater()
                && !ClientAccess.oxygenMinecraft.player.isInLava()
                && isUnsupportedBlock(block);
    }

    private boolean isUnsupportedBlock(BlockState block) {

        return block.is(Blocks.AIR) || block.getCollisionShape(ClientAccess.oxygenMinecraft.level, BlockPos.ZERO).isEmpty();
    }
}
