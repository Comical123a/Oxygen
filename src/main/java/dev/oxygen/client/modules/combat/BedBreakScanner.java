package dev.oxygen.client.modules.combat;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.utils.combat.DamageUtils;
import dev.oxygen.client.utils.entity.EntityUtils;

import java.util.Iterator;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;

public class BedBreakScanner implements ClientAccess {
   private final BedAuraModule module;
   private Vec3 eyePosition;
   private float range;
   private float minimumDamage;
   private float maximumSelfDamage;

   private void refreshSettings() {
      LocalPlayer eyePlayer = ClientAccess.oxygenMinecraft.player;

      this.eyePosition = eyePlayer.getEyePosition();

      Float rangeValue = this.module.breakRangeSetting.getValue();
      this.range = rangeValue;

      Float minimumValue = this.module.minDamageSetting.getValue();
      this.minimumDamage = minimumValue;

      Float maximumValue = this.module.maxSelfDamageSetting.getValue();
      this.maximumSelfDamage = maximumValue;
   }

   public BlockPos scanBreakPosition(LivingEntity target) {
      this.refreshSettings();
      float bestDamage = 0.0F;
      BlockPos bestPosition = null;

      Iterator blockEntities = ClientContext.worldStateManager.getBlockEntities().iterator();

      while (blockEntities.hasNext()) {
         BlockEntity candidate = (BlockEntity)blockEntities.next();
         if (candidate.getBlockState().getBlock() instanceof BedBlock) {
            BlockState stateSnapshot = candidate.getBlockState();
            EnumProperty partProperty = BedBlock.PART;

            if (((BedPart)stateSnapshot.getValue(partProperty)) != BedPart.FOOT) {
               BlockPos rangePosition = candidate.getBlockPos();
               Vec3 rangeCenterSnapshot = Vec3.atCenterOf(rangePosition);

               if (!(rangeCenterSnapshot.distanceTo(this.eyePosition) > this.range)) {
                  BlockPos targetPosition = candidate.getBlockPos();
                  Vec3 targetCenterSnapshot = Vec3.atCenterOf(targetPosition);
                  LivingEntity damageTarget = target;

                  float targetDamage = DamageUtils.getBedDamage(targetCenterSnapshot, damageTarget);

                  BlockPos selfPosition = candidate.getBlockPos();
                  Vec3 selfCenterSnapshot = Vec3.atCenterOf(selfPosition);
                  LocalPlayer selfPlayer = ClientAccess.oxygenMinecraft.player;

                  float selfDamage = DamageUtils.getBedDamage(selfCenterSnapshot, selfPlayer);

                  if (selfDamage >= EntityUtils.getPlayerHealthWithAbsorption()) {
                     if (this.module.antiSuicideSetting.getValue()) {
                        continue;
                     }
                  }

                  if (!(selfDamage > this.maximumSelfDamage)
                     && !(targetDamage < this.minimumDamage)
                     && (bestPosition == null || targetDamage > bestDamage)) {
                     bestPosition = candidate.getBlockPos();
                     bestDamage = targetDamage;
                  }
               }
            }
         }
      }

      return bestPosition;
   }

   public BedBreakScanner(BedAuraModule module) {
      this.module = module;
   }
}
