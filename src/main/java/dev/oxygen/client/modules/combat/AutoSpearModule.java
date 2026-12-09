package dev.oxygen.client.modules.combat;

import dev.oxygen.client.ClientAccess;
import dev.oxygen.client.ClientContext;
import dev.oxygen.client.events.EventHandler;
import dev.oxygen.client.events.EventStage;
import dev.oxygen.client.events.LocalPlayerPreTickEvent;
import dev.oxygen.client.events.LocalPlayerSendPositionEvent;
import dev.oxygen.client.events.LocalPlayerTickEvent;
import dev.oxygen.client.events.MinecraftStartAttackEvent;
import dev.oxygen.client.events.PacketEvent;
import dev.oxygen.client.events.WorldRenderEvent;
import dev.oxygen.client.managers.ConfigurationManager;
import dev.oxygen.client.managers.RotationManager;
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.settings.BooleanSetting;
import dev.oxygen.client.settings.EnumSetting;
import dev.oxygen.client.settings.NamedEntry;
import dev.oxygen.client.settings.NumberSetting;
import dev.oxygen.client.settings.RegistrySetSetting;
import dev.oxygen.client.settings.Setting;
import dev.oxygen.client.settings.StringSetting;
import dev.oxygen.client.settings.options.EntitySortChoice;
import dev.oxygen.client.utils.KeyUtils;
import dev.oxygen.client.utils.chat.ChatUtils;
import dev.oxygen.client.utils.combat.RaycastUtils;
import dev.oxygen.client.utils.inventory.ItemUtils;
import dev.oxygen.client.utils.world.WorldUtils;
import dev.oxygen.mixin.MinecraftAccessor;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class AutoSpearModule extends Module {
   private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
   private static final DateTimeFormatter HEADER_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
   private static AutoSpearModule instance;
   private final Setting<Boolean> autoRedeploySetting;
   private final Setting<Integer> redeployBufferSetting;
   private final Setting<Boolean> nullifyLeftClickSetting;
   private final Setting<Boolean> syncLeftClickSetting;
   private final Setting<AimbotActivation> aimbotActivationSetting;
   private final Setting<String> aimbotHoldKeySetting;
   private final Setting<Boolean> onlyWhileChargingSetting;
   private final Setting<EntitySortChoice> prioritySetting;
   private final Setting<Boolean> stickyTargetSetting;
   private final Setting<AimTarget> aimTargetSetting;
   private final Setting<Double> fovSetting;
   private final Setting<Boolean> aimOnSendSetting;
   private final Setting<Double> extraLeadSetting;
   private final Setting<Boolean> instantLookSetting;
   private final Setting<Double> aimSpeedSetting;
   private final Setting<Boolean> matchTargetYSetting;
   private final Setting<Double> yToleranceSetting;
   private final Setting<Boolean> avoidGroundSetting;
   private final Setting<Double> groundClearanceSetting;
   private final Setting<Double> maxRangeSetting;
   private final Setting<Boolean> ignoreWallsSetting;
   private final Setting<Set<EntityType<?>>> targetEntitiesSetting;
   private final Setting<Boolean> ignoreFriendsSetting;
   private final Setting<Boolean> debugPassesSetting;
   private final Setting<DebugOutputChoice> debugOutputSetting;
   private Entity target;
   private Entity lockedTarget;
   private boolean pendingRestart;
   private InteractionHand pendingHand;
   private boolean yAlignEngaged;
   private boolean alignJump;
   private boolean alignSneak;
   private double lastAlignY = Double.NaN;
   private double alignStep;
   private double safeStep;
   private int heldVerticalKey;
   private boolean heldVerticalForced;
   private final Map<Integer, ServerTrack> serverTracks = new HashMap<>();
   private boolean aimSent;
   private float sentYaw;
   private float sentPitch;
   private final Int2IntOpenHashMap chargeContacts = new Int2IntOpenHashMap();
   private int comboTick;
   private int lastUseTicks = -1;
   private boolean syncingLeftClick;
   private Entity passTarget;
   private int passTickCount;
   private int passGrace = -1;
   private int passPrevHurt;
   private boolean passEngaged;
   private boolean passInReach;
   private boolean passTooClose;
   private boolean passLined;
   private boolean passLinedFast;
   private boolean passLinedAway;
   private boolean passLinedTired;
   private boolean passBlocked;
   private boolean passPredicted;
   private boolean passServerHit;
   private boolean passRotOverridden;
   private boolean passSwitched;
   private int passSetbacks;
   private double passClosest;
   private double passLinedClosing;
   private double passNeeded;
   private int passCount;
   private int passHits;
   private double passStatsLead = Double.NaN;
   private final List<String> passLog = new ArrayList<>();
   private boolean logHeaderWritten;
   private boolean logPathAnnounced;

   public AutoSpearModule() {
      super("AutoSpear", "Shoots down everyone with a spear", ModuleCategory.COMBAT, new String[0]);
      instance = this;
      this.autoRedeploySetting = this.add(new BooleanSetting("AutoRedeploy", true));
      this.redeployBufferSetting = this.add(
         new NumberSetting<>("RedeployBuffer", 5, 1, 20, value -> this.autoRedeploySetting.getValue())
      );
      this.nullifyLeftClickSetting = this.add(new BooleanSetting("NullifyLeftClick", true));
      this.syncLeftClickSetting = this.add(new BooleanSetting("SyncLeftClick", false));
      this.aimbotActivationSetting = this.add(new EnumSetting<>("AimbotActivation", AimbotActivation.NONE));
      this.aimbotHoldKeySetting = this.add(
         new StringSetting(
            "AimbotHoldKey", "", value -> this.aimbotActivationSetting.getValue() == AimbotActivation.KEYBIND
         )
      );
      this.onlyWhileChargingSetting = this.add(
         new BooleanSetting(
            "OnlyWhileCharging", false, value -> this.aimbotActivationSetting.getValue() != AimbotActivation.NONE
         )
      );
      this.prioritySetting = this.add(
         new EnumSetting<>(
            "Priority",
            EntitySortChoice.CROSSHAIR,
            value -> this.aimbotActivationSetting.getValue() != AimbotActivation.NONE
         )
      );
      this.stickyTargetSetting = this.add(
         new BooleanSetting(
            "StickyTarget", true, value -> this.aimbotActivationSetting.getValue() != AimbotActivation.NONE
         )
      );
      this.aimTargetSetting = this.add(
         new EnumSetting<>(
            "AimTarget", AimTarget.BODY, value -> this.aimbotActivationSetting.getValue() != AimbotActivation.NONE
         )
      );
      this.fovSetting = this.add(
         new NumberSetting<>(
            "Fov", 360.0, 0.0, 360.0, value -> this.aimbotActivationSetting.getValue() != AimbotActivation.NONE
         ).withUnit("°")
      );
      this.aimOnSendSetting = this.add(
         new BooleanSetting(
            "AimOnSend", true, value -> this.aimbotActivationSetting.getValue() != AimbotActivation.NONE
         )
      );
      this.extraLeadSetting = this.add(
         new NumberSetting<>(
            "ExtraLead",
            0.0,
            -5.0,
            8.0,
            value -> this.aimbotActivationSetting.getValue() != AimbotActivation.NONE
                  || this.syncLeftClickSetting.getValue()
         )
      );
      this.instantLookSetting = this.add(
         new BooleanSetting(
            "InstantLook", false, value -> this.aimbotActivationSetting.getValue() != AimbotActivation.NONE
         )
      );
      this.aimSpeedSetting = this.add(
         new NumberSetting<>(
            "AimSpeed",
            5.0,
            0.0,
            20.0,
            value -> this.aimbotActivationSetting.getValue() != AimbotActivation.NONE
                  && !this.instantLookSetting.getValue()
         )
      );
      this.matchTargetYSetting = this.add(new BooleanSetting("MatchTargetY", false));
      this.yToleranceSetting = this.add(
         new NumberSetting<>("YTolerance", 0.5, 0.0, 3.0, value -> this.matchTargetYSetting.getValue())
      );
      this.avoidGroundSetting = this.add(
         new BooleanSetting("AvoidGround", true, value -> this.matchTargetYSetting.getValue())
      );
      this.groundClearanceSetting = this.add(
         new NumberSetting<>(
            "GroundClearance",
            2.0,
            0.5,
            6.0,
            value -> this.matchTargetYSetting.getValue() && this.avoidGroundSetting.getValue()
         )
      );
      this.maxRangeSetting = this.add(new NumberSetting<>("MaxRange", 256.0, 1.0, 512.0).withUnit("m"));
      this.ignoreWallsSetting = this.add(new BooleanSetting("IgnoreWalls", false));
      this.targetEntitiesSetting = this.add(
         new RegistrySetSetting<EntityType<?>>("TargetEntities", BuiltInRegistries.ENTITY_TYPE)
      );
      this.ignoreFriendsSetting = this.add(new BooleanSetting("IgnoreFriends", true));
      this.debugPassesSetting = this.add(new BooleanSetting("DebugPasses", false));
      this.debugOutputSetting = this.add(
         new EnumSetting<>(
            "DebugOutput", DebugOutputChoice.FILE, value -> this.debugPassesSetting.getValue()
         )
      );
   }

   @Override
   public void onEnable() {
      this.target = null;
      this.lockedTarget = null;
      this.pendingRestart = false;
      this.pendingHand = null;
      this.resetYAlign();
      this.chargeContacts.clear();
      this.lastUseTicks = -1;
      this.syncingLeftClick = false;
      this.passTarget = null;
      this.passGrace = -1;
      this.passCount = 0;
      this.passHits = 0;
      this.logHeaderWritten = false;
      this.serverTracks.clear();
      this.aimSent = false;
   }

   @Override
   public void onDisable() {
      this.target = null;
      this.lockedTarget = null;
      this.pendingRestart = false;
      this.pendingHand = null;
      this.resetYAlign();
      this.chargeContacts.clear();
      this.lastUseTicks = -1;
      this.syncingLeftClick = false;
      this.passTarget = null;
      this.passGrace = -1;
      this.serverTracks.clear();
      this.aimSent = false;
   }

   @Override
   public String getInfo() {
      return this.target != null ? this.target.getName().getString() : null;
   }

   @EventHandler
   private void onTick(LocalPlayerPreTickEvent event) {
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      if (player == null || ClientAccess.oxygenMinecraft.level == null || ClientAccess.oxygenMinecraft.gameMode == null) {
         this.resetYAlign();
         return;
      }
      boolean holdingSpear = this.isHoldingSpear();
      if (this.aimbotActivationSetting.getValue() != AimbotActivation.NONE && this.isAimbotHeld() && holdingSpear) {
         if (!this.stickyTargetSetting.getValue()
            || this.lockedTarget == null
            || !this.isValidTarget(this.lockedTarget)) {
            this.lockedTarget = this.selectTarget();
         }
         this.target = !this.onlyWhileChargingSetting.getValue() || player.isUsingItem() ? this.lockedTarget : null;
      } else {
         this.target = null;
         this.lockedTarget = null;
      }
      this.updateYAlign();
      if (this.pendingRestart && this.pendingHand != null) {
         ClientAccess.oxygenMinecraft.gameMode.useItem(player, this.pendingHand);
         this.pendingRestart = false;
         this.pendingHand = null;
         return;
      }
      if (!this.autoRedeploySetting.getValue()) {
         return;
      }
      if (!player.isUsingItem()) {
         return;
      }
      ItemStack useItem = player.getUseItem();
      if (useItem.isEmpty() || useItem.getUseAnimation() != ItemUseAnimation.SPEAR) {
         return;
      }
      KineticWeapon kineticWeapon = useItem.get(DataComponents.KINETIC_WEAPON);
      if (kineticWeapon == null) {
         return;
      }
      int maxUseTicks = kineticWeapon.computeDamageUseDuration();
      int ticksUsed = player.getTicksUsingItem();
      if (ticksUsed >= maxUseTicks - this.redeployBufferSetting.getValue()) {
         this.pendingHand = player.getUsedItemHand();
         ClientAccess.oxygenMinecraft.gameMode.releaseUsingItem(player);
         this.pendingRestart = true;
      }
   }

   private void updateYAlign() {
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      if (player == null) {
         this.resetYAlign();
         return;
      }
      double y = player.getY();
      if (this.heldVerticalKey != 0 && !Double.isNaN(this.lastAlignY)) {
         double moved = (y - this.lastAlignY) * this.heldVerticalKey;
         if (moved > 0.05 && moved < 10.0) {
            this.safeStep = moved;
            if (this.heldVerticalForced) {
               this.alignStep = moved;
            }
         }
      }
      this.lastAlignY = y;
      if (!this.matchTargetYSetting.getValue() || this.target == null || !player.isFallFlying()) {
         this.stopYAlign();
      } else {
         double step = Math.max(this.alignStep, this.safeStep);
         if (step <= 0.0) {
            step = 3.0;
         }
         double floorY = Double.NEGATIVE_INFINITY;
         if (this.avoidGroundSetting.getValue()) {
            double clearance = this.groundClearanceSetting.getValue();
            double depth = clearance + step * 2.0 + 2.0;
            AABB box = player.getBoundingBox();
            Vec3 motion = tickMotion(player);
            double ground = Math.max(
               this.groundBelow(box, depth), this.groundBelow(box.move(motion.x, 0.0, motion.z), depth)
            );
            floorY = ground + clearance;
         }
         double dy = Math.max(this.serverPos(this.target).y, floorY) - y;
         double deadZone = Math.max(this.yToleranceSetting.getValue(), this.alignStep / 2.0);
         this.yAlignEngaged = true;
         this.alignJump = y < floorY || dy > deadZone;
         this.alignSneak = !this.alignJump && dy < -deadZone && y - step >= floorY;
      }
      this.heldVerticalForced = this.yAlignEngaged && (this.alignJump || this.alignSneak);
      if (!player.isFallFlying()) {
         this.heldVerticalKey = 0;
      } else if (ClientAccess.oxygenMinecraft.options.keyJump.isDown()) {
         this.heldVerticalKey = 1;
      } else if (ClientAccess.oxygenMinecraft.options.keyShift.isDown()) {
         this.heldVerticalKey = -1;
      } else {
         this.heldVerticalKey = 0;
      }
   }

   private double groundBelow(AABB box, double depth) {
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      ClientLevel level = ClientAccess.oxygenMinecraft.level;
      double ground = Double.NEGATIVE_INFINITY;
      AABB below = new AABB(box.minX, box.minY - depth, box.minZ, box.maxX, box.minY, box.maxZ);
      for (VoxelShape shape : level.getBlockCollisions(player, below)) {
         ground = Math.max(ground, shape.max(Direction.Axis.Y));
      }
      Vec3 feet = new Vec3((box.minX + box.maxX) / 2.0, box.minY, (box.minZ + box.maxZ) / 2.0);
      BlockHitResult hit = level.clip(
         new ClipContext(
            feet,
            feet.add(0.0, -depth, 0.0),
            ClipContext.Block.COLLIDER,
            ClipContext.Fluid.ANY,
            player
         )
      );
      if (hit.getType() != HitResult.Type.MISS) {
         ground = Math.max(ground, hit.getLocation().y);
      }
      return ground;
   }

   private void stopYAlign() {
      this.yAlignEngaged = false;
      this.alignJump = false;
      this.alignSneak = false;
   }

   private void resetYAlign() {
      this.stopYAlign();
      this.lastAlignY = Double.NaN;
      this.alignStep = 0.0;
      this.safeStep = 0.0;
      this.heldVerticalKey = 0;
      this.heldVerticalForced = false;
   }

   public static Boolean getForcedKeyState(KeyMapping key) {
      AutoSpearModule module = instance;
      if (module == null
         || !module.isToggled()
         || !module.yAlignEngaged
         || ClientAccess.oxygenMinecraft.player == null) {
         return null;
      }
      if (key == ClientAccess.oxygenMinecraft.options.keyJump) {
         return module.alignJump;
      } else {
         return key == ClientAccess.oxygenMinecraft.options.keyShift ? module.alignSneak : null;
      }
   }

   @EventHandler
   private void onPostTick(LocalPlayerTickEvent event) {
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      if (player == null || ClientAccess.oxygenMinecraft.level == null || ClientAccess.oxygenMinecraft.gameMode == null) {
         return;
      }
      this.comboTick++;
      if (this.comboTick % 200 == 0) {
         this.serverTracks.values().removeIf(track -> this.comboTick - track.tick() > 400);
      }
      if (this.debugPassesSetting.getValue()) {
         this.trackPass();
      } else {
         this.passTarget = null;
      }
      if (!this.syncLeftClickSetting.getValue() || !player.isUsingItem()) {
         this.chargeContacts.clear();
         this.lastUseTicks = -1;
         return;
      }
      int useTicks = player.getTicksUsingItem();
      if (useTicks < this.lastUseTicks) {
         this.chargeContacts.clear();
      }
      this.lastUseTicks = useTicks;
      if (this.chargeWillDamage()) {
         this.leftClick();
      }
   }

   private boolean chargeWillDamage() {
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      ItemStack useItem = player.getUseItem();
      if (useItem.isEmpty() || useItem.getUseAnimation() != ItemUseAnimation.SPEAR) {
         return false;
      }
      KineticWeapon kineticWeapon = useItem.get(DataComponents.KINETIC_WEAPON);
      if (kineticWeapon == null || kineticWeapon.damageConditions().isEmpty()) {
         return false;
      }
      int engagedTicks = player.getTicksUsingItem() - kineticWeapon.delayTicks();
      if (engagedTicks < 0) {
         return false;
      }
      AttackRange range = useItem.get(DataComponents.ATTACK_RANGE);
      if (range == null) {
         range = AttackRange.defaultFor(player);
      }
      Vec3 look = player.getLookAngle();
      double step = look.dot(tickMotion(player));
      double attackerSpeed = step * 20.0;
      Sweep sweep = this.chargeSweep(range, look, step);
      if (sweep == null) {
         return false;
      }
      Vec3 start = sweep.start();
      Vec3 end = sweep.end();
      double margin = range.hitboxMargin();
      boolean damages = false;
      for (Entity entity : ClientAccess.oxygenMinecraft.level.getEntities(
         player, new AABB(start, end).inflate(margin + 8.0), this::isComboTarget
      )) {
         AABB box = entity.getBoundingBox().move(this.serverOffset(entity)).inflate(margin);
         if (!box.contains(start) && box.clip(start, end).isEmpty()) {
            continue;
         }
         int id = entity.getId();
         if (this.chargeContacts.containsKey(id)
            && this.comboTick - this.chargeContacts.get(id) < kineticWeapon.contactCooldownTicks()) {
            continue;
         }
         double relativeSpeed = Math.max(0.0, attackerSpeed - look.dot(tickMotion(entity)) * 20.0);
         boolean damage = passes(kineticWeapon.damageConditions(), engagedTicks, attackerSpeed, relativeSpeed);
         if (damage
            || passes(kineticWeapon.knockbackConditions(), engagedTicks, attackerSpeed, relativeSpeed)
            || passes(kineticWeapon.dismountConditions(), engagedTicks, attackerSpeed, relativeSpeed)) {
            this.chargeContacts.put(id, this.comboTick);
         }
         damages |= damage;
      }
      return damages;
   }

   private Sweep chargeSweep(AttackRange range, Vec3 look, double step) {
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      Vec3 eye = player.getEyePosition();
      Vec3 start = eye.add(look.scale(range.effectiveMinRange(player)));
      Vec3 end = eye.add(look.scale(range.effectiveMaxRange(player) + Math.max(0.0, step)));
      BlockHitResult blockHit = ClientAccess.oxygenMinecraft.level.clip(
         new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)
      );
      if (blockHit.getType() == HitResult.Type.MISS) {
         return new Sweep(start, end, false);
      }
      end = blockHit.getLocation();
      if (eye.distanceToSqr(end) < eye.distanceToSqr(start)) {
         return null;
      }
      return new Sweep(start, end, true);
   }

   private void trackPass() {
      if (this.passTarget != null && this.passGrace >= 0) {
         this.notePassHurt();
         if (this.passGrace-- == 0 || this.passServerHit) {
            this.finishPass();
         }
         return;
      }
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      ItemStack useItem = player.getUseItem();
      KineticWeapon kineticWeapon = player.isUsingItem() ? useItem.get(DataComponents.KINETIC_WEAPON) : null;
      boolean near = this.target != null
         && kineticWeapon != null
         && kineticWeapon.damageConditions().isPresent()
         && !this.target.isRemoved()
         && player.getEyePosition().distanceTo(this.target.getBoundingBox().getCenter()) < 12.0;
      if (this.passTarget == null) {
         if (!near) {
            return;
         }
         this.startPass();
      } else if (!near || this.target != this.passTarget || this.passTickCount >= 80) {
         this.passSwitched = this.target != null && this.target != this.passTarget;
         this.passGrace = 4;
         this.notePassHurt();
         return;
      }
      this.passTickCount++;
      AttackRange range = useItem.get(DataComponents.ATTACK_RANGE);
      if (range == null) {
         range = AttackRange.defaultFor(player);
      }
      KineticWeapon.Condition damage = kineticWeapon.damageConditions().get();
      Vec3 look = player.getLookAngle();
      double step = look.dot(tickMotion(player));
      double attackerSpeed = step * 20.0;
      double closing = Math.max(0.0, attackerSpeed - look.dot(tickMotion(this.passTarget)) * 20.0);
      int engagedTicks = player.getTicksUsingItem() - kineticWeapon.delayTicks();
      boolean engaged = engagedTicks >= 0 && engagedTicks <= damage.maxDurationTicks();
      boolean fast = engaged && damage.test(engagedTicks, attackerSpeed, closing, 1.0);
      AABB box = this.passTarget.getBoundingBox().move(this.serverOffset(this.passTarget)).inflate(range.hitboxMargin());
      Vec3 eye = player.getEyePosition();
      double minReach = range.effectiveMinRange(player);
      double maxReach = range.effectiveMaxRange(player) + Math.max(0.0, step);
      double nearest = Math.sqrt(box.distanceToSqr(eye));
      double farthest = Math.sqrt(
         Mth.square(Math.max(Math.abs(eye.x - box.minX), Math.abs(eye.x - box.maxX)))
            + Mth.square(Math.max(Math.abs(eye.y - box.minY), Math.abs(eye.y - box.maxY)))
            + Mth.square(Math.max(Math.abs(eye.z - box.minZ), Math.abs(eye.z - box.maxZ)))
      );
      Vec3 start = eye.add(look.scale(minReach));
      boolean lined = box.contains(start) || box.clip(start, eye.add(look.scale(maxReach))).isPresent();
      Sweep sweep = this.chargeSweep(range, look, step);
      boolean reached = sweep != null
         && (box.contains(sweep.start()) || box.clip(sweep.start(), sweep.end()).isPresent());
      this.passClosest = Math.min(this.passClosest, nearest);
      this.passInReach |= nearest <= maxReach && farthest >= minReach;
      this.passTooClose |= farthest < minReach;
      this.passEngaged |= engaged;
      if (lined) {
         this.passLined = true;
         this.passLinedFast |= fast;
         this.passLinedAway |= attackerSpeed <= 0.0;
         this.passLinedTired |= !engaged;
         this.passLinedClosing = Math.max(this.passLinedClosing, closing);
      }
      this.passBlocked |= lined && fast && !reached;
      this.passPredicted |= reached && fast;
      this.passNeeded = damage.minRelativeSpeed();
      this.notePassHurt();
      if (this.debugOutputSetting.getValue() != DebugOutputChoice.CHAT) {
         Vec3 toCenter = box.getCenter().subtract(eye);
         double along = toCenter.dot(look);
         double perp = toCenter.subtract(look.scale(along)).length();
         ServerTrack track = this.serverTrack(this.passTarget.getRootVehicle());
         this.passLog.add(
            String.format(
               Locale.ROOT,
               "  t=%d near=%.2f along=%.2f perp=%.2f reach=%.2f-%.2f lined=%d reached=%d engaged=%d/%d fast=%d you=%.1fb/s closing=%.1fb/s aimed-ahead=%.2f update-age=%d target-vel=%.2fb/t",
               this.passTickCount,
               nearest,
               along,
               perp,
               minReach,
               maxReach,
               lined ? 1 : 0,
               reached ? 1 : 0,
               engagedTicks,
               damage.maxDurationTicks(),
               fast ? 1 : 0,
               attackerSpeed,
               closing,
               this.serverOffset(this.passTarget).length(),
               this.comboTick - track.tick(),
               track.velocity().length()
            )
         );
      }
   }

   private void startPass() {
      this.passTarget = this.target;
      this.passTickCount = 0;
      this.passGrace = -1;
      this.passEngaged = false;
      this.passInReach = false;
      this.passTooClose = false;
      this.passLined = false;
      this.passLinedFast = false;
      this.passLinedAway = false;
      this.passLinedTired = false;
      this.passBlocked = false;
      this.passPredicted = false;
      this.passServerHit = false;
      this.passRotOverridden = false;
      this.passSwitched = false;
      this.passSetbacks = 0;
      this.passClosest = Double.MAX_VALUE;
      this.passLinedClosing = 0.0;
      this.passNeeded = 0.0;
      this.passPrevHurt = this.passTarget instanceof LivingEntity living ? living.hurtTime : 0;
      this.passLog.clear();
   }

   private void notePassHurt() {
      if (this.passTarget instanceof LivingEntity living) {
         if (living.hurtTime > this.passPrevHurt) {
            this.passServerHit = true;
         }
         this.passPrevHurt = living.hurtTime;
      }
   }

   private void finishPass() {
      double lead = this.extraLeadSetting.getValue();
      if (lead != this.passStatsLead) {
         this.passCount = 0;
         this.passHits = 0;
         this.passStatsLead = lead;
      }
      this.passCount++;
      if (this.passServerHit) {
         this.passHits++;
      }
      String why;
      if (this.passServerHit) {
         why = "HIT";
      } else if (this.passSwitched && !this.passPredicted) {
         why = "MISS - the aimbot switched to another target mid-pass";
      } else if (!this.passEngaged) {
         why = "MISS - spear wasn't engaged (still in its delay after deploying or redeploying)";
      } else if (this.passSetbacks > 0) {
         why = String.format(
            "MISS - the server set you back %d time(s) this pass, so it had you somewhere else", this.passSetbacks
         );
      } else if (this.passRotOverridden) {
         why = "MISS - another module changed the look sent to the server (turn off modules that rotate)";
      } else if (this.passPredicted) {
         why = "MISS - lined up and fast enough here, but the server didn't count it (try extra-lead, or they blocked with a shield)";
      } else if (this.passBlocked) {
         why = "MISS - a block cut the spear's reach";
      } else if (!this.passInReach) {
         why = this.passTooClose ? "MISS - only got closer than the spear's minimum reach" : "MISS - never got within the spear's reach";
      } else if (!this.passLined) {
         why = "MISS - in reach, but your look wasn't on them";
      } else if (this.passLinedAway) {
         why = "MISS - only lined up once you were past them";
      } else if (this.passLinedTired) {
         why = "MISS - the spear's damage window had run out when you lined up";
      } else {
         why = String.format(
            "MISS - closing speed while lined up was %.1f b/s, the damage needs %.1f", this.passLinedClosing, this.passNeeded
         );
      }
      DebugOutputChoice output = this.debugOutputSetting.getValue();
      if (output != DebugOutputChoice.FILE) {
         ChatUtils.printChat(
            Component.literal(
               String.format(
                  Locale.ROOT,
                  "%s  [%d ticks, closest %.1f | %d/%d hit at extra-lead %.1f]",
                  why,
                  this.passTickCount,
                  this.passClosest,
                  this.passHits,
                  this.passCount,
                  lead
               )
            ),
            ChatUtils.moduleSignature(this),
            ChatUtils.MessagePriority.MID
         );
      }
      if (output != DebugOutputChoice.CHAT) {
         List<String> lines = new ArrayList<>();
         if (!this.logHeaderWritten) {
            lines.add(this.debugHeader());
         }
         lines.add(
            String.format(
               Locale.ROOT,
               "[%s] %s | target=%s ticks=%d closest=%.2f lined-closing=%.1fb/s needed=%.1fb/s setbacks=%d | %d/%d hit at extra-lead %.1f",
               LocalDateTime.now().format(TIME_FORMAT),
               why,
               this.entityName(this.passTarget),
               this.passTickCount,
               this.passClosest,
               this.passLinedClosing,
               this.passNeeded,
               this.passSetbacks,
               this.passHits,
               this.passCount,
               lead
            )
         );
         lines.addAll(this.passLog);
         if (this.writeDebugFile(lines)) {
            this.logHeaderWritten = true;
         }
      }
      this.passTarget = null;
      this.passGrace = -1;
   }

   private String debugHeader() {
      return String.format(
         Locale.ROOT,
         "=== %s | aim-on-send=%s sticky-target=%s instant-look=%s speed=%.1f aim-target=%s extra-lead=%.1f match-target-y=%s avoid-ground=%s ground-clearance=%.1f sync-left-click=%s ping=%.0fms ===",
         LocalDateTime.now().format(HEADER_TIME_FORMAT),
         this.aimOnSendSetting.getValue(),
         this.stickyTargetSetting.getValue(),
         this.instantLookSetting.getValue(),
         this.aimSpeedSetting.getValue(),
         this.aimTargetSetting.getValue().getName(),
         this.extraLeadSetting.getValue(),
         this.matchTargetYSetting.getValue(),
         this.avoidGroundSetting.getValue(),
         this.groundClearanceSetting.getValue(),
         this.syncLeftClickSetting.getValue(),
         this.pingTicks() * 50.0
      );
   }

   private boolean writeDebugFile(List<String> lines) {
      Path file = ConfigurationManager.ROOT_DIRECTORY.resolve("spear-utils-debug.txt");
      try {
         Files.createDirectories(file.getParent());
         Files.write(
            file, lines, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND
         );
      } catch (IOException writeFailure) {
         ChatUtils.printChat(
            Component.literal("Couldn't write the debug file: " + writeFailure.getMessage()),
            ChatUtils.moduleSignature(this),
            ChatUtils.MessagePriority.HIGH
         );
         return false;
      }
      if (!this.logPathAnnounced) {
         ChatUtils.printChat(
            Component.literal("Debug passes are going to " + file.toAbsolutePath()),
            ChatUtils.moduleSignature(this),
            ChatUtils.MessagePriority.LOW
         );
         this.logPathAnnounced = true;
      }
      return true;
   }

   private static boolean passes(
      Optional<KineticWeapon.Condition> condition, int ticks, double speed, double relativeSpeed
   ) {
      return condition.isPresent() && condition.get().test(ticks, speed, relativeSpeed, 1.0);
   }

   private static Vec3 tickMotion(Entity entity) {
      Entity root = entity.getRootVehicle();
      return new Vec3(root.getX() - root.xo, root.getY() - root.yo, root.getZ() - root.zo);
   }

   private Vec3 serverPos(Entity entity) {
      Entity root = entity.getRootVehicle();
      ServerTrack track = this.serverTrack(root);
      int age = this.comboTick - track.tick();
      Vec3 velocity = age > 4 ? Vec3.ZERO : track.velocity();
      double ahead = Math.min(age + this.pingTicks() + this.extraLeadSetting.getValue(), 8.0);
      boolean flying = root instanceof LivingEntity living && living.isFallFlying();
      Vec3 pos = track.base().add(velocity.x * ahead, flying ? velocity.y * ahead : 0.0, velocity.z * ahead);
      if (pos.distanceToSqr(root.position()) > 64.0) {
         pos = root.position();
      }
      return pos.add(entity.position().subtract(root.position()));
   }

   private Vec3 serverOffset(Entity entity) {
      return this.serverPos(entity).subtract(entity.position());
   }

   private ServerTrack serverTrack(Entity entity) {
      Vec3 base = entity.getPositionCodec().getBase();
      ServerTrack track = this.serverTracks.get(entity.getId());
      if (track == null) {
         track = new ServerTrack(base, this.comboTick, Vec3.ZERO);
         this.serverTracks.put(entity.getId(), track);
      } else if (!base.equals(track.base())) {
         Vec3 velocity = base.subtract(track.base()).scale(1.0 / Math.max(1, this.comboTick - track.tick()));
         if (velocity.lengthSqr() > 100.0) {
            velocity = Vec3.ZERO;
         }
         track = new ServerTrack(base, this.comboTick, velocity);
         this.serverTracks.put(entity.getId(), track);
      }
      return track;
   }

   private double pingTicks() {
      if (ClientAccess.oxygenMinecraft.getConnection() == null) {
         return 0.0;
      }
      PlayerInfo info = ClientAccess.oxygenMinecraft.getConnection().getPlayerInfo(ClientAccess.oxygenMinecraft.player.getUUID());
      return info == null ? 0.0 : info.getLatency() / 50.0;
   }

   private void leftClick() {
      this.syncingLeftClick = true;
      try {
         ((MinecraftAccessor)ClientAccess.oxygenMinecraft).attack();
      } finally {
         this.syncingLeftClick = false;
      }
   }

   @EventHandler
   private void onWorldRender(WorldRenderEvent.Main event) {
      if (this.target != null && ClientAccess.oxygenMinecraft.player != null) {
         this.aim(this.target, event.getPartialTick());
      }
   }

   @EventHandler
   private void onSendPosition(LocalPlayerSendPositionEvent event) {
      if (event.getStage() != EventStage.Pre) {
         return;
      }
      this.aimSent = false;
      if (!this.aimOnSendSetting.getValue() || this.target == null) {
         return;
      }
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      if (player == null || this.target.isRemoved() || !this.target.isAlive()) {
         return;
      }
      double height = switch (this.aimTargetSetting.getValue()) {
         case HEAD -> this.target.getEyeHeight(this.target.getPose());
         case BODY -> this.target.getEyeHeight(this.target.getPose()) / 2.0F;
         case FEET -> 0.0;
      };
      Vec3 aimAt = this.serverPos(this.target).add(0.0, height, 0.0);
      Vec3 eye = player.getEyePosition();
      double dx = aimAt.x - eye.x;
      double dy = aimAt.y - eye.y;
      double dz = aimAt.z - eye.z;
      float yaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
      event.setYaw(player.getYRot() + Mth.wrapDegrees(yaw - player.getYRot()));
      event.setPitch(pitch);
      this.sentYaw = event.getYaw();
      this.sentPitch = event.getPitch();
      this.aimSent = true;
   }

   @EventHandler
   private void onPacketSend(PacketEvent.Send event) {
      if (!this.aimSent
         || !(event.getPacket() instanceof ServerboundMovePlayerPacket packet)
         || !packet.hasRotation()) {
         return;
      }
      this.aimSent = false;
      if (this.passTarget == null) {
         return;
      }
      if (Math.abs(Mth.wrapDegrees(packet.getYRot(this.sentYaw) - this.sentYaw)) > 1.0F
         || Math.abs(packet.getXRot(this.sentPitch) - this.sentPitch) > 1.0F) {
         this.passRotOverridden = true;
      }
   }

   @EventHandler
   private void onPacketReceive(PacketEvent.Receive event) {
      if (this.passTarget != null && this.passGrace < 0 && event.getPacket() instanceof ClientboundPlayerPositionPacket) {
         this.passSetbacks++;
      }
   }

   private void aim(Entity entity, float delta) {
      Vec3 entityPosition = entity.getPosition(delta);
      Vec3 offset = this.serverOffset(entity);
      double x = entityPosition.x + offset.x;
      double y = entityPosition.y + offset.y;
      double z = entityPosition.z + offset.z;
      switch (this.aimTargetSetting.getValue()) {
         case HEAD -> y += entity.getEyeHeight(entity.getPose());
         case BODY -> y += entity.getEyeHeight(entity.getPose()) / 2.0F;
         case FEET -> {
         }
      }
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      double deltaX = x - player.getX();
      double deltaZ = z - player.getZ();
      double deltaY = y - (player.getY() + player.getEyeHeight(player.getPose()));
      double angle = Math.toDegrees(Math.atan2(deltaZ, deltaX)) - 90.0;
      if (this.instantLookSetting.getValue()) {
         player.setYRot((float)angle);
      } else {
         double deltaAngle = Mth.wrapDegrees(angle - player.getYRot());
         double toRotate = this.aimSpeedSetting.getValue() * (deltaAngle >= 0.0 ? 1.0 : -1.0) * delta;
         if ((toRotate >= 0.0 && toRotate > deltaAngle) || (toRotate < 0.0 && toRotate < deltaAngle)) {
            toRotate = deltaAngle;
         }
         player.setYRot(player.getYRot() + (float)toRotate);
      }
      double horizontalDistance = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
      angle = -Math.toDegrees(Math.atan2(deltaY, horizontalDistance));
      if (this.instantLookSetting.getValue()) {
         player.setXRot((float)angle);
      } else {
         double deltaAngle = Mth.wrapDegrees(angle - player.getXRot());
         double toRotate = this.aimSpeedSetting.getValue() * (deltaAngle >= 0.0 ? 1.0 : -1.0) * delta;
         if ((toRotate >= 0.0 && toRotate > deltaAngle) || (toRotate < 0.0 && toRotate < deltaAngle)) {
            toRotate = deltaAngle;
         }
         player.setXRot(player.getXRot() + (float)toRotate);
      }
   }

   @EventHandler
   private void onStartAttack(MinecraftStartAttackEvent event) {
      if (this.syncingLeftClick) {
         return;
      }
      if (this.nullifyLeftClickSetting.getValue() && this.isHoldingSpear()) {
         event.cancel();
      }
   }

   private boolean isValidTarget(Entity entity) {
      if (entity == ClientAccess.oxygenMinecraft.player || entity == ClientAccess.oxygenMinecraft.getCameraEntity()) {
         return false;
      }
      if (!(entity instanceof LivingEntity) || !entity.isAlive()) {
         return false;
      }
      if (WorldUtils.getEntityDistance(entity, false) > this.maxRangeSetting.getValue()) {
         return false;
      }
      if (!this.targetEntitiesSetting.getValue().isEmpty()
         && !this.targetEntitiesSetting.getValue().contains(entity.getType())) {
         return false;
      }
      if (!this.ignoreWallsSetting.getValue() && !RaycastUtils.hasVisibleEntitySample(entity)) {
         return false;
      }
      if (entity instanceof Player player) {
         if (player.isCreative() || player.isSpectator()) {
            return false;
         }
         if (this.ignoreFriendsSetting.getValue() && ClientContext.socialRegistry.isFriendPlayer(player)) {
            return false;
         }
      }
      return this.inFov(entity);
   }

   private boolean isComboTarget(Entity entity) {
      if (entity == ClientAccess.oxygenMinecraft.player || entity == ClientAccess.oxygenMinecraft.getCameraEntity()) {
         return false;
      }
      if (!(entity instanceof LivingEntity) || !entity.isAlive()) {
         return false;
      }
      if (ClientAccess.oxygenMinecraft.player.isPassengerOfSameVehicle(entity)) {
         return false;
      }
      if (!this.targetEntitiesSetting.getValue().isEmpty()
         && !this.targetEntitiesSetting.getValue().contains(entity.getType())) {
         return false;
      }
      if (entity instanceof Player player) {
         if (player.isCreative() || player.isSpectator()) {
            return false;
         }
         if (this.ignoreFriendsSetting.getValue() && ClientContext.socialRegistry.isFriendPlayer(player)) {
            return false;
         }
      }
      return true;
   }

   private boolean inFov(Entity entity) {
      double fov = this.fovSetting.getValue();
      if (fov >= 360.0) {
         return true;
      }
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      float[] angle = RotationManager.calculateRotations(
         player.getEyePosition(), entity.getBoundingBox().getCenter()
      );
      double xDist = Mth.degreesDifferenceAbs(angle[0], player.getYRot());
      double yDist = Mth.degreesDifferenceAbs(angle[1], player.getXRot());
      return Math.hypot(xDist, yDist) <= fov;
   }

   private boolean isHoldingSpear() {
      LocalPlayer player = ClientAccess.oxygenMinecraft.player;
      return player != null && (ItemUtils.isSpear(player.getMainHandItem()) || ItemUtils.isSpear(player.getOffhandItem()));
   }

   private boolean isAimbotHeld() {
      if (ClientAccess.oxygenMinecraft.player == null || ClientAccess.oxygenMinecraft.getWindow() == null) {
         return false;
      }
      if (ClientAccess.oxygenMinecraft.gui.screen() != null) {
         return false;
      }
      boolean left = ClientAccess.oxygenMinecraft.mouseHandler.isLeftPressed();
      boolean right = ClientAccess.oxygenMinecraft.mouseHandler.isRightPressed();
      return switch (this.aimbotActivationSetting.getValue()) {
         case NONE -> false;
         case KEYBIND -> this.isAimbotKeyHeld();
         case LEFT_CLICK -> left;
         case RIGHT_CLICK -> right;
         case EITHER_CLICK -> left || right;
      };
   }

   private boolean isAimbotKeyHeld() {
      String bindingText = this.aimbotHoldKeySetting.getValue();
      if (bindingText == null || bindingText.isBlank() || "none".equalsIgnoreCase(bindingText)) {
         return false;
      }
      try {
         return KeyUtils.isPhysicallyDown(KeyUtils.parseKeybind(bindingText));
      } catch (RuntimeException invalidBinding) {
         return false;
      }
   }

   private Entity selectTarget() {
      Entity selected = null;
      Comparator<Entity> comparator = this.prioritySetting.getValue().getComparator();
      for (Entity candidate : ClientAccess.oxygenMinecraft.level.entitiesForRendering()) {
         if (this.isValidTarget(candidate) && (selected == null || comparator.compare(candidate, selected) < 0)) {
            selected = candidate;
         }
      }
      return selected;
   }

   private String entityName(Entity entity) {
      return entity == null ? "?" : entity.getName().getString();
   }

   private record ServerTrack(Vec3 base, int tick, Vec3 velocity) {
   }

   private record Sweep(Vec3 start, Vec3 end, boolean blocked) {
   }

   public enum AimbotActivation implements NamedEntry {
      NONE("None"),
      KEYBIND("Keybind"),
      LEFT_CLICK("Left Click"),
      RIGHT_CLICK("Right Click"),
      EITHER_CLICK("Either Click");

      private final String displayName;

      AimbotActivation(String displayName) {
         this.displayName = displayName;
      }

      @Override
      public String getName() {
         return this.displayName;
      }
   }

   public enum AimTarget implements NamedEntry {
      HEAD("Head"),
      BODY("Body"),
      FEET("Feet");

      private final String displayName;

      AimTarget(String displayName) {
         this.displayName = displayName;
      }

      @Override
      public String getName() {
         return this.displayName;
      }
   }

   public enum DebugOutputChoice implements NamedEntry {
      CHAT("Chat"),
      FILE("File"),
      BOTH("Both");

      private final String displayName;

      DebugOutputChoice(String displayName) {
         this.displayName = displayName;
      }

      @Override
      public String getName() {
         return this.displayName;
      }
   }
}
