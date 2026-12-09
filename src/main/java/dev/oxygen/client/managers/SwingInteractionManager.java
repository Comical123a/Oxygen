package dev.oxygen.client.managers;

import net.minecraft.world.entity.EntityTypes;

import dev.oxygen.client.modules.misc.SwingModule.HandChoice;

import dev.oxygen.client.utils.combat.BoundingBoxUtils;
import dev.oxygen.client.utils.entity.SwingAction;
import dev.oxygen.client.utils.network.PacketSender;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.events.PacketEvent;
import dev.oxygen.client.events.CrystalPlacementEvent;
import dev.oxygen.client.events.EventHandler;
import dev.oxygen.client.events.LocalPlayerTickEvent;
import dev.oxygen.client.events.bus.EventBus;
import dev.oxygen.client.modules.client.AntiCheatModule;
import dev.oxygen.client.modules.misc.SwingModule;
import dev.oxygen.client.settings.Setting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.util.thread.BlockableEventLoop;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.AABB;

public final class SwingInteractionManager implements ClientAccess {
   private static final AntiCheatModule antiCheat;
   private static final SwingModule swingModule;
   private final List<PendingCrystalPlacement> pendingCrystals;

   public SwingInteractionManager() {
      List<PendingCrystalPlacement> pending = new ArrayList<>(initialCrystalCapacity());
      this.pendingCrystals = Collections.synchronizedList(pending);
      EventBus eventBus = ClientAccess.eventBus;
      eventBus.subscribe(this);
   }

   private static int initialCrystalCapacity() {
      return 10;
   }

   static {
      antiCheat = ClientContext.getModule(AntiCheatModule.class);
      swingModule = ClientContext.getModule(SwingModule.class);
   }

   public boolean tryTrackCrystalPlacement(BlockPos position) {
      if (this.isCrystalPlacementLimited()) {
         return false;
      }

      this.pendingCrystals.add(new PendingCrystalPlacement(position, System.currentTimeMillis() + 300L));
      ClientAccess.eventBus.post(new CrystalPlacementEvent(position));
      return true;
   }

   @EventHandler
   private void onLocalPlayerTickEvent(LocalPlayerTickEvent event) {
      this.pendingCrystals.removeIf(pending -> {
         long expiresAt = pending.expiresAtMillis();
         return expiresAt <= System.currentTimeMillis();
      });
   }

   public void swing(
      InteractionHand hand, SwingAction action, boolean packetOnly
   ) {
      AntiCheatModule antiCheatSnapshot = antiCheat;
      if (!action.isEnabled(antiCheatSnapshot)) {
         if (!packetOnly) {
            this.swingClientSide(hand);
         }
      } else {
         if (packetOnly) {
            PacketSender.sendSwing(hand);
         } else {
            LocalPlayer player = ClientAccess.oxygenMinecraft.player;
            player.swing(hand, SwingAnimation.DEFAULT, true);
         }
      }
   }

   public void swing(InteractionHand hand, SwingAction action) {
      boolean packetOnly = false;
      this.swing(hand, action, packetOnly);
   }

   public void swingPacket(InteractionHand hand, SwingAction action) {
      boolean packetOnly = true;
      this.swing(hand, action, packetOnly);
   }

   public void swingClientSide(InteractionHand hand) {
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      if (player.isSwinging() && player.getSwingAnimation(0.0F) < 0.5F) {
         return;
      }

      SwingModule moduleSnapshot = swingModule;
      if (moduleSnapshot.isToggled()) {
         Setting<HandChoice> handSetting = moduleSnapshot.handSetting;
         InteractionHand overrideHand = handSetting.getValue().getHand();
         if (overrideHand != null) {
            hand = overrideHand;
         }
      }

      player.swing(hand, SwingAnimation.DEFAULT, true);
   }

   public boolean isCrystalPlacementLimited() {
      AntiCheatModule antiCheatSnapshot = antiCheat;
      if (!antiCheatSnapshot.isPaperPlacement()) {
         return false;
      }

      int pendingCount = this.pendingCrystals.size();

      return pendingCount >= 9;
   }

   @EventHandler
   private void onPacketReceive(
      PacketEvent.Receive event
   ) {
      PacketEvent.Receive packetEvent = event;
      if (packetEvent.getPacket() instanceof ClientboundAddEntityPacket packet) {
         if (packet.getType() == EntityTypes.END_CRYSTAL) {
            EntityType spawnTypeSnapshot = packet.getType();
            double spawnXSnapshot = packet.getX();
            double spawnYSnapshot = packet.getY();
            double spawnZ = packet.getZ();
            AABB spawnBoundsSnapshot = spawnTypeSnapshot.getSpawnAABB(spawnXSnapshot, spawnYSnapshot, spawnZ);
            double inset = -BoundingBoxUtils.blockCornerInset;
            AABB crystalBounds = spawnBoundsSnapshot.inflate(inset);
            BlockableEventLoop<?> executor = ClientAccess.oxygenMinecraft;
            Runnable removePlacement = () -> this.pendingCrystals.removeIf(pending -> {
               AABB placementBounds = new AABB(capturePlacementPosition(pending));
               return crystalBounds.intersects(placementBounds);
            });
            executor.execute(removePlacement);
         }
      }
   }

   private static BlockPos capturePlacementPosition(PendingCrystalPlacement pending) {
      return pending.position();
   }

   private record PendingCrystalPlacement(
      BlockPos position,
      long expiresAtMillis
   ) {
   }
}
