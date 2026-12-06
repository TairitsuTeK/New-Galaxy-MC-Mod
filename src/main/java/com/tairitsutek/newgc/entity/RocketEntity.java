package com.tairitsutek.newgc.entity;

import com.tairitsutek.newgc.Planets.ModDimensions;
import com.tairitsutek.newgc.block.LaunchPadBlock;
import com.tairitsutek.newgc.block.MachinesBlock;
import com.tairitsutek.newgc.event.SpaceReturnData;
import com.tairitsutek.newgc.network.RocketOrbitPacket;
import com.tairitsutek.newgc.particle.ModParticleTypes;
import com.tairitsutek.newgc.space.CrashCraterManager;
import com.tairitsutek.newgc.space.SpaceLocations;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 可发射的一阶/二阶/三阶火箭。
 * <p>
 * 状态机：停靠（IDLE）→ 点火倒计时（COUNTDOWN）→ 上升（ASCENT）→ 轨道（ORBIT）。
 * 上升阶段为自由飞行：可以 360° 转向、平飞或俯冲；高速俯冲撞地会坠毁爆炸，
 * 轻触地面则安全着陆。到达轨道高度后由玩家在星图中选择目标星球，
 * 火箭连同玩家一起传送到目的地，不再返回发射平台。
 * <p>
 * 发射时 3x3 发射平台会被拆下并存入火箭储物舱（按 F 打开）。
 */
public class RocketEntity extends Entity {

    public static final int STATE_IDLE = 0;
    public static final int STATE_COUNTDOWN = 1;
    public static final int STATE_ASCENT = 2;
    public static final int STATE_DESCENT = 3;
    public static final int STATE_ORBIT = 4;
    public static final int STATE_DRIFT = 5;

    /** 点火到升空的倒计时（tick）：10 秒。 */
    public static final int COUNTDOWN_TICKS = 200;
    /** 一阶火箭上升到轨道的总时长（tick）：960 tick = 48 秒。 */
    public static final int ASCENT_TICKS_TIER1 = RocketFlightProfile.ascentTicks(1);
    /** 二阶火箭上升到轨道的总时长（tick）：750 tick = 37.5 秒。 */
    public static final int ASCENT_TICKS_TIER2 = RocketFlightProfile.ascentTicks(2);
    /** 三阶火箭上升到轨道的总时长（tick）：600 tick = 30 秒。 */
    public static final int ASCENT_TICKS_TIER3 = RocketFlightProfile.ascentTicks(3);
    /** 兼容旧调用；默认按一阶火箭计算。 */
    public static final int ASCENT_TICKS = ASCENT_TICKS_TIER1;
    /** 没有可用目标时，星图保留的倒计时；结束后自动进入漂流。 */
    public static final int NO_TARGET_GRACE_TICKS = 100;
    /** 漂流维度内的起点；X 由发射星系决定，沿 Y 轴向下漂移。 */
    private static final double SPACE_DRIFT_START_Y = 128.0D;
    private static final double SPACE_DRIFT_START_Z = 0.0D;
    private static final double SPACE_DRIFT_SPEED_Y = 0.6D;
    /** 原版虚空判定：Y < minBuildHeight - 64。 */
    public static final double VANILLA_VOID_OFFSET = 64.0D;
    /** 虚空伤害间隔（tick）。 */
    private static final int DRIFT_DAMAGE_INTERVAL = 20;
    /** 未成功创建太空维度时的旧版原维度下降兜底速度。 */
    private static final double LEGACY_DRIFT_FALL_SPEED = 0.6D;
    private static final double LEGACY_DRIFT_DAMAGE_ALTITUDE = 120.0D;
    /**
     * 俯冲坠毁判定：向下速度超过该值（格/tick）时撞击地面会爆炸。
     * 0.5 格/tick = 10 格/秒，只有真正的高速俯冲才会坠毁。
     */
    private static final double CRASH_MIN_DOWN_SPEED = 0.5D;
    /** 坠毁爆炸威力：原版 TNT 的 10 倍。 */
    private static final float CRASH_EXPLOSION_POWER = 4.0F * 10.0F;
    /** 储物舱容量。 */
    public static final int CARGO_SIZE = 9;
    /** 火箭燃料箱容量（单位仅用于界面显示，当前创造模式不消耗）。 */
    public static final int FUEL_CAPACITY = 1000;
    /** 落点需要预留的空方块高度（保证玩家头部不会卡进地形）。 */
    public static final int LANDING_CLEARANCE = 5;

    // ===== 飞行控制输入位掩码（C2S） =====
    /** W：低头 / 俯冲。 */
    public static final int CONTROL_FORWARD = 1;
    /** S：抬头。 */
    public static final int CONTROL_BACK = 1 << 1;
    /** A：左偏航。 */
    public static final int CONTROL_LEFT = 1 << 2;
    /** D：右偏航。 */
    public static final int CONTROL_RIGHT = 1 << 3;
    /** Q：左滚。 */
    public static final int CONTROL_ROLL_LEFT = 1 << 4;
    /** E：右滚。 */
    public static final int CONTROL_ROLL_RIGHT = 1 << 5;

    private static final float PITCH_STEP = 1.0F;
    private static final float YAW_STEP = 2.0F;
    private static final float ROLL_STEP = 2.0F;

    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TIMER =
            SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.INT);
    /** 火箭等级：1 = 一阶，2 = 二阶，3 = 三阶。 */
    private static final EntityDataAccessor<Integer> DATA_TIER =
            SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.INT);
    /** 起飞点维度；太空天空渲染据此选择最近行星图标。 */
    private static final EntityDataAccessor<String> DATA_ORIGIN_DIMENSION =
            SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.STRING);
    /** 起飞点的 Y 坐标，客户端用它复算上升曲线。 */
    private static final EntityDataAccessor<Float> DATA_START_Y =
            SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.FLOAT);
    /** 火箭滚转角（度）；俯仰和偏航使用原版实体旋转。 */
    private static final EntityDataAccessor<Float> DATA_ROLL =
            SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.FLOAT);

    /** 停靠的发射平台位置（3x3 最小角），仅用于停靠状态。 */
    @Nullable
    private BlockPos launchPadPos;
    /** 起飞星球/卫星及平台中心，用于太空漂流死亡后的返航。 */
    @Nullable
    private ResourceKey<Level> originDimension;
    private double originX;
    private double originY;
    private double originZ;
    private int flightTicks;
    /** 轨道通知剩余 tick：进入轨道或重新登录后的一小段时间内会重复通知客户端打开星图。 */
    private int announceTicks;
    /** 上一 tick 的滚转角，用于渲染插值。 */
    private float zRotO;

    // ===== 客户端预测（只用于视觉平滑，服务端仍是唯一权威）=====
    /** 最近一次收到的服务端位置。 */
    private double serverPosX;
    private double serverPosY;
    private double serverPosZ;
    private boolean hasServerPos;
    /** 与服务端位置误差超过该距离时直接吸附（8 格）。 */
    private static final double SERVER_SNAP_DISTANCE_SQR = 64.0D;
    /** 每 tick 向服务端位置修正的比例，越小越平滑但收敛越慢。 */
    private static final double SERVER_CORRECTION = 0.20D;

    /** 储物舱：发射时收纳拆下的发射平台。 */
    private final SimpleContainer cargo = new SimpleContainer(CARGO_SIZE);

    /** 燃料箱：1 格燃料物品槽；当前创造模式不消耗燃料，物品也不会被消耗。 */
    private final SimpleContainer fuelTank = new SimpleContainer(1);
    /** 当前燃料量；创造模式始终为满，不随飞行减少。 */
    private int fuel = FUEL_CAPACITY;

    /** 同步给燃料箱界面的数据：0 = 当前燃料，1 = 容量。 */
    private final ContainerData fuelData = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? RocketEntity.this.fuel : FUEL_CAPACITY;
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) {
                RocketEntity.this.fuel = value;
            }
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public RocketEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.setNoGravity(true);
    }

    //region 同步数据
    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        builder.define(DATA_STATE, STATE_IDLE);
        builder.define(DATA_TIMER, 0);
        builder.define(DATA_TIER, RocketDestinations.TIER_1);
        builder.define(DATA_ORIGIN_DIMENSION, "");
        builder.define(DATA_START_Y, 0.0F);
        builder.define(DATA_ROLL, 0.0F);
    }

    public int getState() {
        return this.entityData.get(DATA_STATE);
    }

    private void setState(int state) {
        this.entityData.set(DATA_STATE, state);
    }

    public int getTimer() {
        return this.entityData.get(DATA_TIMER);
    }

    private void setTimer(int timer) {
        this.entityData.set(DATA_TIMER, timer);
    }

    /** 火箭等级：一阶、二阶或三阶。 */
    public int getTier() {
        return this.entityData.get(DATA_TIER);
    }

    public void setTier(int tier) {
        // 当前可获取的火箭为一至四阶；后续加入五阶及以上物品时，
        // 把上限改为 RocketFlightProfile.MAX_TIER 即可复用完整速度表。
        this.entityData.set(DATA_TIER,
                Math.max(RocketDestinations.TIER_1,
                        Math.min(RocketDestinations.TIER_4, tier)));
    }

    /** 火箭滚转角（度）。 */
    public float getZRot() {
        return this.entityData.get(DATA_ROLL);
    }

    public void setZRot(float roll) {
        this.entityData.set(DATA_ROLL, roll);
    }

    /** 发射全过程的竖直进度（0-1）：当前高度相对起飞点/轨道高度的比例。 */
    public float getFlightProgress() {
        return this.getFlightProgress(1.0F);
    }

    /**
     * 按渲染插值后的竖直位移计算进度，HUD 每帧调用即可实时变化。
     */
    public float getFlightProgress(float partialTicks) {
        double y = Mth.lerp((double) partialTicks, this.yo, this.getY());
        double startY = this.getStartY();
        double targetY = this.orbitY();
        if (targetY <= startY) {
            return 1.0F;
        }
        return Mth.clamp((float) ((y - startY) / (targetY - startY)), 0.0F, 1.0F);
    }

    /** 相对起飞点的水平偏移距离，HUD 用来显示转向后的实际航线偏移。 */
    public double getHorizontalDistanceFromLaunch() {
        double dx = this.getX() - this.getOriginX();
        double dz = this.getZ() - this.getOriginZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * 渲染插值后的完整朝向：Y 轴偏航、X 轴俯仰、绕箭体纵轴滚转。
     * <p>
     * 模型和粒子共用同一个四元数，保证尾焰始终贴着喷口。
     * 滚转绕局部 Y 轴（火箭纵轴）进行，因此不会改变机头/尾焰的指向，
     * 只会让助推器和尾翼绕箭体旋转，符合真实火箭的滚转。
     */
    public Quaternionf getOrientation(float partialTicks) {
        float pitch = Mth.rotLerp(partialTicks, this.xRotO, this.getXRot());
        float yaw = Mth.rotLerp(partialTicks, this.yRotO, this.getYRot());
        float roll = Mth.rotLerp(partialTicks, this.zRotO, this.getZRot());
        return new Quaternionf()
                .rotateY((float) Math.toRadians(180.0F - yaw))
                .rotateX((float) Math.toRadians(pitch))
                .rotateY((float) Math.toRadians(roll));
    }

    /**
     * 服务端应用客户端控制输入；只允许在上升阶段改变姿态。
     */
    public void handleControlInput(int mask) {
        if (this.getState() != STATE_ASCENT) {
            return;
        }

        if ((mask & CONTROL_FORWARD) != 0) {
            // 允许 360° 无死角转向：俯仰不再限制 ±60°，而是连续绕圈。
            this.setXRot(Mth.wrapDegrees(this.getXRot() + PITCH_STEP));
        }
        if ((mask & CONTROL_BACK) != 0) {
            this.setXRot(Mth.wrapDegrees(this.getXRot() - PITCH_STEP));
        }
        if ((mask & CONTROL_LEFT) != 0) {
            this.setYRot(Mth.wrapDegrees(this.getYRot() - YAW_STEP));
        }
        if ((mask & CONTROL_RIGHT) != 0) {
            this.setYRot(Mth.wrapDegrees(this.getYRot() + YAW_STEP));
        }
        if ((mask & CONTROL_ROLL_LEFT) != 0) {
            this.setZRot(Mth.wrapDegrees(this.getZRot() - ROLL_STEP));
        }
        if ((mask & CONTROL_ROLL_RIGHT) != 0) {
            this.setZRot(Mth.wrapDegrees(this.getZRot() + ROLL_STEP));
        }
    }

    /** 当前等级对应的上升时长；HUD 与客户端插值共用。 */
    public int getAscentTicks() {
        return RocketFlightProfile.ascentTicks(this.getTier());
    }

    /** 当前等级下，从所在天体可前往的目标名称。 */
    public String destinationSummary() {
        return RocketDestinations.targetSummary(this.level().dimension(), this.getTier());
    }

    public Component destinationSummaryComponent() {
        return RocketDestinations.targetSummaryComponent(
                this.level().dimension(), this.getTier());
    }

    /** 当前等级下是否有可前往的目标（包含本星球降落）。 */
    public boolean hasDestination() {
        return RocketDestinations.hasAnyTarget(this.level().dimension(), this.getTier());
    }

    /** 是否有除本星球以外的目标；没有时保留 5 秒漂流倒计时。 */
    public boolean hasOtherDestination() {
        return RocketDestinations.hasAnyOtherTarget(
                this.level().dimension(), this.getTier());
    }

    /** 没有其他天体目标时，轨道阶段剩余自动漂流倒计时；其他状态返回 0。 */
    public int getDriftCountdownTicks() {
        return this.getState() == STATE_ORBIT && !this.hasOtherDestination()
                ? Math.max(0, this.getTimer()) : 0;
    }

    /** 起飞点维度；客户端太空天空用它选择最近行星图标。 */
    @Nullable
    public ResourceKey<Level> getOriginDimension() {
        String value = this.entityData.get(DATA_ORIGIN_DIMENSION);
        if (value.isEmpty()) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(value);
        return id == null ? null : ResourceKey.create(Registries.DIMENSION, id);
    }

    public void setOrigin(@Nullable ResourceKey<Level> dimension,
                          double x, double y, double z) {
        this.originDimension = dimension;
        this.originX = x;
        this.originY = y;
        this.originZ = z;
        this.entityData.set(DATA_ORIGIN_DIMENSION,
                dimension == null ? "" : dimension.location().toString());
    }

    public double getOriginX() {
        return this.originX;
    }

    public double getOriginY() {
        return this.originY;
    }

    public double getOriginZ() {
        return this.originZ;
    }

    /** 把旧火箭的储物舱与燃料箱复制到太空中的新火箭。 */
    public void copyCargoFrom(RocketEntity source) {
        for (int i = 0; i < CARGO_SIZE; i++) {
            this.cargo.setItem(i, source.cargo.getItem(i).copy());
        }
        this.fuelTank.setItem(0, source.fuelTank.getItem(0).copy());
        this.fuel = source.fuel;
    }

    /** 抵达太空维度后启动漂流，不再依赖原维度的轨道状态。 */
    public void startSpaceDrift() {
        this.setState(STATE_DRIFT);
        this.flightTicks = 0;
        this.setTimer(0);
        this.announceTicks = 0;
        this.noPhysics = true;
        this.setDeltaMovement(Vec3.ZERO);
    }

    /** 起飞点高度。 */
    public double getStartY() {
        return this.entityData.get(DATA_START_Y).doubleValue();
    }

    private void setStartY(double y) {
        this.entityData.set(DATA_START_Y, (float) y);
    }

    /**
     * 轨道高度（相对起飞点的固定爬升距离）。
     * <p>
     * 不再被原版建筑高度上限截断：火箭是实体，可以飞到建筑高度之上。
     */
    private double orbitY() {
        return this.getStartY() + RocketFlightProfile.orbitClimb(this.getTier());
    }

    /** 太空漂流的 Y 危险线：与原版虚空判定一致。 */
    public double getSpaceVoidY() {
        return this.level().getMinBuildHeight() - VANILLA_VOID_OFFSET;
    }

    /** 旧版原维度漂流兜底危险高度；太空维度不会使用它。 */
    public double getLegacyDriftDamageY() {
        double desired = this.getStartY() + LEGACY_DRIFT_DAMAGE_ALTITUDE;
        double belowOrbit = this.orbitY() - 64.0D;
        double floor = this.level().getMinBuildHeight() + 48.0D;
        return Mth.clamp(Math.min(desired, belowOrbit), floor, this.orbitY());
    }
    //endregion
    //region 发射平台
    @Nullable
    public BlockPos getLaunchPadPos() {
        return this.launchPadPos;
    }

    public void setLaunchPadPos(@Nullable BlockPos pos) {
        this.launchPadPos = pos;
    }

    /**
     * 火箭是否正停靠在完整的 3x3 发射平台上。
     */
    public boolean isOnLaunchPad() {
        BlockPos pad = this.launchPadPos;
        if (pad == null) {
            return false;
        }
        return LaunchPadBlock.isCompletePad(this.level(), pad);
    }

    /** 是否处于可以点火的停靠状态。 */
    public boolean isReadyToLaunch() {
        return this.getState() == STATE_IDLE
                && this.launchPadPos != null
                && LaunchPadBlock.isCompletePad(this.level(), this.launchPadPos);
    }

    /**
     * 点火：进入倒计时。发射平台此时**不再回收**，火箭仍然立在平台上；
     * 平台会在倒计时结束、真正起飞的瞬间才拆下并收进储物舱。
     *
     * @return 是否成功进入倒计时
     */
    public boolean ignite() {
        if (!this.isReadyToLaunch()) {
            return false;
        }
        BlockPos pad = this.launchPadPos;

        this.setXRot(0.0F);
        this.setYRot(0.0F);
        this.setZRot(0.0F);

        this.setState(STATE_COUNTDOWN);
        this.setTimer(COUNTDOWN_TICKS);
        this.flightTicks = 0;
        this.announceTicks = 0;
        this.noPhysics = true;
        this.setStartY(this.getY());
        this.setOrigin(this.level().dimension(), this.getX(), this.getY(), this.getZ());

        return true;
    }

    /**
     * 拆掉 3x3 发射平台，并把平台物品放进储物舱。
     */
    private void dismantleLaunchPad(BlockPos pad) {
        int normalPads = 0;
        int advancedPads = 0;
        for (int dx = 0; dx < LaunchPadBlock.MULTIBLOCK_SIZE; dx++) {
            for (int dz = 0; dz < LaunchPadBlock.MULTIBLOCK_SIZE; dz++) {
                BlockPos pos = pad.offset(dx, 0, dz);
                BlockState state = this.level().getBlockState(pos);
                if (LaunchPadBlock.isPadState(state)) {
                    if (state.is(MachinesBlock.TIER2_LAUNCH_PAD.get())) {
                        advancedPads++;
                    } else {
                        normalPads++;
                    }
                    if (this.level() instanceof ServerLevel serverLevel) {
                        // 发射台被拆下时产生方块碎屑与烟尘，而不是瞬间消失。
                        serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                                pos.getX() + 0.5D, pos.getY() + 0.35D, pos.getZ() + 0.5D,
                                14, 0.32D, 0.12D, 0.32D, 0.06D);
                        serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                                pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D,
                                2, 0.22D, 0.08D, 0.22D, 0.01D);
                        serverLevel.levelEvent(2001, pos, Block.getId(state));
                    }
                    this.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
            }
        }
        this.launchPadPos = null;

        this.addPadLoot(MachinesBlock.LAUNCH_PAD_ITEM.get(), normalPads);
        this.addPadLoot(MachinesBlock.TIER2_LAUNCH_PAD_ITEM.get(), advancedPads);
    }

    /** 把拆下的平台放进储物舱；放不下时掉落在火箭附近。 */
    private void addPadLoot(Item item, int count) {
        if (count <= 0) {
            return;
        }
        ItemStack leftover = this.cargo.addItem(new ItemStack(item, count));
        if (!leftover.isEmpty() && this.level() instanceof ServerLevel serverLevel) {
            Block.popResource(serverLevel, this.blockPosition(), leftover);
        }
    }

    /** 是否处于上升或轨道状态。 */
    public boolean isFlying() {
        int state = this.getState();
        return state == STATE_ASCENT || state == STATE_ORBIT || state == STATE_DRIFT;
    }

    /** 拆除/收回时返回对应等级的火箭物品。 */
    public Item getDropItem() {
        if (this.getTier() >= RocketDestinations.TIER_4) {
            return MachinesBlock.TIER4_ROCKET_ITEM.get();
        }
        if (this.getTier() >= RocketDestinations.TIER_3) {
            return MachinesBlock.TIER3_ROCKET_ITEM.get();
        }
        return this.getTier() >= RocketDestinations.TIER_2
                ? MachinesBlock.TIER2_ROCKET_ITEM.get()
                : MachinesBlock.ROCKET_ITEM.get();
    }

    /** 储物舱容器，供 GUI 使用。 */
    public SimpleContainer getCargo() {
        return this.cargo;
    }

    /** 燃料箱容器（1 格），供 GUI 与数据同步使用。 */
    public SimpleContainer getFuelTank() {
        return this.fuelTank;
    }

    /** 燃料箱同步数据：0 = 当前燃料，1 = 容量。 */
    public ContainerData getFuelData() {
        return this.fuelData;
    }

    /** 当前燃料量。创造模式下始终为满，不会消耗。 */
    public int getFuel() {
        return this.fuel;
    }

    /** 燃料箱容量。 */
    public int getFuelCapacity() {
        return FUEL_CAPACITY;
    }

    /** 把储物舱物品掉落在火箭位置。 */
    private void dropCargo() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        NonNullList<ItemStack> items = this.cargo.getItems();
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (!stack.isEmpty()) {
                Block.popResource(serverLevel, this.blockPosition(), stack.copy());
            }
        }
        this.cargo.clearContent();

        ItemStack fuelStack = this.fuelTank.getItem(0);
        if (!fuelStack.isEmpty()) {
            Block.popResource(serverLevel, this.blockPosition(), fuelStack.copy());
            this.fuelTank.setItem(0, ItemStack.EMPTY);
        }
    }
    //endregion
    //region 生命周期
    @Override
    public void tick() {
        this.zRotO = this.getZRot();
        super.tick();

        if (this.level().isClientSide()) {
            this.clientTick();
            return;
        }

        this.enforceNoFlight();

        switch (this.getState()) {
            case STATE_IDLE -> this.idleTick();
            case STATE_COUNTDOWN -> this.countdownTick();
            case STATE_ASCENT -> this.ascentTick();
            case STATE_ORBIT -> this.orbitTick();
            case STATE_DRIFT -> this.driftTick();
            case STATE_DESCENT -> this.land();
            default -> this.setState(STATE_IDLE);
        }
    }

    private void idleTick() {
        this.flightTicks = 0;
        this.setDeltaMovement(Vec3.ZERO);

        if (!this.isOnLaunchPad() && !this.onGround()) {
            // 脱离平台后自由落体，避免火箭悬空
            this.setDeltaMovement(0.0D, -0.04D, 0.0D);
            this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
        }
    }

    private void countdownTick() {
        int timer = this.getTimer() - 1;
        this.setTimer(timer);

        if (timer > 0 && timer % 20 == 0) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL,
                    1.0F, 1.0F + (COUNTDOWN_TICKS - timer) / (float) COUNTDOWN_TICKS);
        }

        if (timer <= 0) {
            // 起飞瞬间才拆掉 3x3 发射平台并收进储物舱：
            // 倒计时期间火箭必须仍然立在平台上。
            BlockPos pad = this.launchPadPos;
            if (pad != null) {
                this.dismantleLaunchPad(pad);
            }

            this.setState(STATE_ASCENT);
            this.flightTicks = 0;
            // 上升阶段使用原版碰撞移动，才能检测俯冲撞地与坠毁。
            this.noPhysics = false;
            for (Entity passenger : this.getPassengers()) {
                if (passenger instanceof Player player) {
                    player.displayClientMessage(
                            Component.translatable("message.newgc.rocket.launched"), true);
                }
            }
        }
    }

    /**
     * 上升阶段（服务端权威，自由飞行）。
     * <p>
     * 火箭沿当前机头方向以该等级对应的速度前进，不再用脚本锁死竖直位置：
     * 玩家可以 360° 自由转向、平飞或俯冲。机头朝上即可爬升，到达轨道高度
     * 后自动进入轨道；高速俯冲撞地会坠毁爆炸，轻触地面则安全着陆。
     * <p>
     * 位置由服务端直接推进，客户端只接收 (x,y,z) 并做原版插值；
     * 不再在客户端强行修正高度，也不再使用会与发射平台/建筑互相卡住的碰撞移动。
     */
    private void ascentTick() {
        this.flightTicks++;
        this.setTimer(this.flightTicks);

        // 机头方向：局部 +Y 经俯仰/偏航/滚转旋转后得到世界方向。
        Vector3f nose = new Vector3f(0.0F, 1.0F, 0.0F)
                .rotate(this.getOrientation(1.0F));

        double speedPerTick = RocketFlightProfile.ascentSpeed(this.getTier()) / 20.0D;
        Vec3 step = new Vec3(
                nose.x * speedPerTick,
                nose.y * speedPerTick,
                nose.z * speedPerTick);

        // 用 setPos 直接推进：火箭起飞点通常被发射平台/建筑包围，
        // 原版 move() 的实体碰撞会把 6 格高的箭体卡在平台上，导致“原地不动”。
        // 这里只在下落时检查前方是否有地形，用于着陆/坠毁判定。
        AABB swept = this.getBoundingBox().expandTowards(step);
        boolean blocked = false;
        for (var shape : this.level().getBlockCollisions(this, swept)) {
            if (!shape.isEmpty()) {
                blocked = true;
                break;
            }
        }

        if (step.y < 0.0D && blocked) {
            if (step.y < -CRASH_MIN_DOWN_SPEED) {
                this.crash();
            } else {
                this.land();
            }
            return;
        }

        this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);
        // 强制每 tick 同步位置：高速飞行时客户端需要连续的位置包。
        this.hasImpulse = true;

        // 到达轨道高度：进入轨道。
        if (this.getY() >= this.orbitY()) {
            this.setPos(this.getX(), this.orbitY(), this.getZ());
            this.enterOrbit();
        }
    }

    /**
     * 高速俯冲坠毁：产生原版 TNT 10 倍威力的爆炸与浓烟，火箭本体销毁，
     * 乘客会被爆炸伤害。储物舱物品先掉落在坠毁点，避免物资直接消失。
     */
    private void crash() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            this.discard();
            return;
        }

        double x = this.getX();
        double y = this.getY();
        double z = this.getZ();

        this.dropCargo();

        for (Entity passenger : this.getPassengers()) {
            if (passenger instanceof ServerPlayer player) {
                player.displayClientMessage(
                        Component.translatable("message.newgc.rocket.crashed"), false);
            }
        }

        // 先做一次不破坏方块的爆炸：伤害/击退/音效立即生效，不会卡主线程。
        serverLevel.explode(this, x, y + 1.0D, z,
                CRASH_EXPLOSION_POWER, Level.ExplosionInteraction.NONE);
        // 弹坑分帧生成，避免 40 点威力爆炸在同一 tick 内破坏大量方块造成卡顿。
        CrashCraterManager.enqueue(serverLevel, x, y, z, CrashCraterManager.CRATER_RADIUS);
        serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                x, y + 2.0D, z, 60, 3.0D, 1.5D, 3.0D, 0.03D);
        serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                x, y + 2.5D, z, 40, 2.5D, 1.0D, 2.5D, 0.02D);

        this.discard();
    }

    /**
     * 进入轨道：停在轨道高度并通知乘客打开星图。
     */
    private void enterOrbit() {
        this.setState(STATE_ORBIT);
        this.flightTicks = 0;
        boolean hasDestination = this.hasDestination();
        boolean hasOtherDestination = this.hasOtherDestination();
        // 本星球降落始终可选；只有完全没有其他天体目标时才保留漂流倒计时。
        this.setTimer(hasOtherDestination ? 0 : NO_TARGET_GRACE_TICKS);
        this.setDeltaMovement(Vec3.ZERO);
        this.setPos(this.getX(), this.orbitY(), this.getZ());
        this.noPhysics = true;

        this.setXRot(0.0F);
        this.setYRot(0.0F);
        this.setZRot(0.0F);

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.NEUTRAL, 2.0F, 0.6F);

        for (Entity passenger : this.getPassengers()) {
            if (passenger instanceof ServerPlayer serverPlayer) {
                if (hasDestination) {
                    serverPlayer.displayClientMessage(Component.translatable(
                            "message.newgc.rocket.orbit_targets",
                            Component.translatable(
                                    RocketDestinations.tierNameKey(this.getTier())),
                            this.destinationSummaryComponent()), false);
                } else {
                    serverPlayer.displayClientMessage(Component.translatable(
                            "message.newgc.rocket.no_targets",
                            NO_TARGET_GRACE_TICKS / 20), false);
                }
                serverPlayer.displayClientMessage(
                        Component.translatable("message.newgc.rocket.orbit"), true);
            }
        }
        this.announceOrbit();
    }

    private void orbitTick() {
        this.setDeltaMovement(Vec3.ZERO);
        this.setPos(this.getX(), this.orbitY(), this.getZ());

        // 没有其他天体目标：星图仍可选择本星球降落，倒计时结束后自动进入漂流。
        if (!this.hasOtherDestination()) {
            int timer = this.getTimer();
            if (timer > 0) {
                this.setTimer(timer - 1);
                if ((timer - 1) % 20 == 0 && timer > 1) {
                    for (Entity passenger : this.getPassengers()) {
                        if (passenger instanceof ServerPlayer serverPlayer) {
                            serverPlayer.displayClientMessage(Component.translatable(
                                    "message.newgc.rocket.no_targets_countdown",
                                    (timer - 1) / 20), true);
                        }
                    }
                }
            } else {
                this.beginDrift();
                return;
            }
        } else if (this.getTimer() != 0) {
            this.setTimer(0);
        }

        if (this.announceTicks > 0) {
            this.announceTicks--;
            // 每 20 tick 重复通知一次，方便网络卡顿或重新登录后仍能弹出星图
            if (this.announceTicks % 20 == 0) {
                this.sendOrbitPacket();
            }
        }
    }

    /**
     * 进入漂流：没有可用目的地时由倒计时或玩家关闭星图触发。
     * <p>
     * 正常路径会把火箭和玩家送入独立的 {@code newgc:space} 空维度，
     * 沿 Y 轴向下漂移；到达原版虚空高度 {@code minBuildHeight - 64} 后
     * 每 20 tick 受到虚空伤害。进入前会记录起飞星球和平台坐标，死亡重生时返回那里。
     *
     * @return 是否成功进入漂流
     */
    public boolean beginDrift() {
        if (this.getState() != STATE_ORBIT || this.hasOtherDestination()) {
            return false;
        }
        if (!(this.level() instanceof ServerLevel sourceLevel)) {
            return false;
        }

        ServerPlayer passenger = null;
        for (Entity entity : this.getPassengers()) {
            if (entity instanceof ServerPlayer serverPlayer) {
                passenger = serverPlayer;
                break;
            }
        }
        if (passenger == null) {
            return false;
        }

        ServerLevel spaceLevel = sourceLevel.getServer().getLevel(ModDimensions.SPACE_LEVEL_KEY);
        if (spaceLevel == null) {
            return this.beginLegacyDrift(passenger);
        }

        ResourceKey<Level> originKey = this.originDimension != null
                ? this.originDimension : sourceLevel.dimension();
        double originX = this.originDimension != null ? this.originX : this.getX();
        double originY = this.originDimension != null ? this.originY : this.getStartY();
        double originZ = this.originDimension != null ? this.originZ : this.getZ();

        RocketEntity arrival = ModEntities.ROCKET.get().create(spaceLevel);
        if (arrival == null) {
            return this.beginLegacyDrift(passenger);
        }

        SpaceReturnData.store(passenger, originKey,
                originX, originY, originZ, passenger.getYRot(), passenger.getXRot());
        passenger.setRespawnPosition(originKey,
                BlockPos.containing(originX, originY, originZ),
                passenger.getYRot(), true, false);

        arrival.setTier(this.getTier());
        arrival.setOrigin(originKey, originX, originY, originZ);
        double startX = SpaceLocations.startX(originKey);
        arrival.copyCargoFrom(this);
        arrival.startSpaceDrift();
        arrival.moveTo(startX, SPACE_DRIFT_START_Y, SPACE_DRIFT_START_Z,
                passenger.getYRot(), passenger.getXRot());

        passenger.stopRiding();
        this.discard();
        spaceLevel.addFreshEntity(arrival);
        passenger.teleportTo(spaceLevel,
                startX, SPACE_DRIFT_START_Y, SPACE_DRIFT_START_Z,
                passenger.getYRot(), passenger.getXRot());
        passenger.startRiding(arrival, true);
        passenger.displayClientMessage(Component.translatable(
                "message.newgc.rocket.drift_start",
                String.format(java.util.Locale.ROOT, "%.1f", this.getSpaceVoidY())), false);
        spaceLevel.playSound(null, startX, SPACE_DRIFT_START_Y, SPACE_DRIFT_START_Z,
                SoundEvents.ELYTRA_FLYING, SoundSource.NEUTRAL, 1.2F, 0.55F);
        return true;
    }

    /** 太空维度不可用时的旧版兜底：仍留在原维度，按高度触发伤害。 */
    private boolean beginLegacyDrift(ServerPlayer passenger) {
        this.setState(STATE_DRIFT);
        this.flightTicks = 0;
        this.setTimer(0);
        this.announceTicks = 0;
        this.noPhysics = true;
        this.setDeltaMovement(Vec3.ZERO);
        passenger.displayClientMessage(Component.translatable(
                "message.newgc.rocket.drift_start_legacy",
                String.format(java.util.Locale.ROOT, "%.1f", this.getLegacyDriftDamageY())), false);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ELYTRA_FLYING, SoundSource.NEUTRAL, 1.2F, 0.55F);
        return true;
    }

    private void driftTick() {
        this.flightTicks++;
        this.setDeltaMovement(Vec3.ZERO);
        this.noPhysics = true;

        if (this.level().dimension().equals(ModDimensions.SPACE_LEVEL_KEY)) {
            spaceDriftTick();
        } else {
            legacyDriftTick();
        }
    }

    /** 太空漂流：沿 Y 轴下降，到达原版虚空高度后开始伤害。 */
    private void spaceDriftTick() {
        double swayZ = Math.cos(this.flightTicks * 0.017D) * 0.04D;
        double voidY = this.getSpaceVoidY();
        double nextY = Math.max(voidY, this.getY() - SPACE_DRIFT_SPEED_Y);
        this.setPos(this.getX(), nextY, this.getZ() + swayZ);

        spawnDriftParticles();
        if (this.getY() > voidY) {
            return;
        }
        if (this.flightTicks % DRIFT_DAMAGE_INTERVAL == 0) {
            damageSurvivalPassengers();
        }
    }

    /** 旧版兜底漂流：原维度缓慢下降，低于安全高度后伤害。 */
    private void legacyDriftTick() {
        double nextY = this.getY() - LEGACY_DRIFT_FALL_SPEED;
        double swayZ = Math.cos(this.flightTicks * 0.017D) * 0.04D;
        this.setPos(this.getX(), nextY, this.getZ() + swayZ);

        spawnDriftParticles();
        if (this.getY() > this.getLegacyDriftDamageY()) {
            return;
        }
        if (this.flightTicks % DRIFT_DAMAGE_INTERVAL == 0) {
            damageSurvivalPassengers();
        }

        if (this.getY() < this.level().getMinBuildHeight() - 64.0D
                && this.getPassengers().isEmpty()) {
            this.discard();
        }
    }

    private void spawnDriftParticles() {
        if (this.flightTicks % 4 == 0 && this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CLOUD,
                    this.getX(), this.getY() + 0.3D, this.getZ(),
                    2, 0.25D, 0.15D, 0.25D, 0.01D);
        }
    }

    /** 创造/旁观模式不受伤，也不发送伤害提示。 */
    private void damageSurvivalPassengers() {
        for (Entity passenger : this.getPassengers()) {
            if (!(passenger instanceof ServerPlayer serverPlayer)
                    || serverPlayer.isCreative() || serverPlayer.isSpectator()) {
                continue;
            }
            serverPlayer.hurt(serverPlayer.damageSources().fellOutOfWorld(), 2.0F);
            serverPlayer.displayClientMessage(
                    Component.translatable("message.newgc.rocket.drift_damage"), true);
        }
    }

    /**
     * 重新通知乘客打开星图（重新登录恢复轨道界面时使用）。
     */
    public void announceOrbit() {
        this.announceTicks = 60;
        this.sendOrbitPacket();
    }

    private void sendOrbitPacket() {
        for (Entity passenger : this.getPassengers()) {
            if (passenger instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new RocketOrbitPacket());
            }
        }
    }

    /**
     * 直接落到当前高度（没有平台时作为安全兜底）。
     */
    private void land() {
        this.setDeltaMovement(Vec3.ZERO);
        this.flightTicks = 0;
        this.noPhysics = false;
        this.setXRot(0.0F);
        this.setYRot(0.0F);
        this.setZRot(0.0F);
        this.setState(STATE_IDLE);

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.NEUTRAL, 1.5F, 0.8F);
    }

    /**
     * 客户端 tick：位置平滑预测 + 生成发射尾焰。
     * <p>
     * 服务端仍是唯一权威；客户端用同一套“机头方向 × 等级速度”预测位置，
     * 每 tick 向服务端最新位置修正 20%，抵消网络抖动带来的偶发卡顿。
     */
    private void clientTick() {
        int state = this.getState();
        if (state == STATE_COUNTDOWN) {
            // 新一次发射：等待服务端第一个上升位置包，避免沿用上一次的旧位置。
            this.hasServerPos = false;
        }
        if (state == STATE_ASCENT) {
            this.predictAscent();
        }
        if (state == STATE_COUNTDOWN || state == STATE_ASCENT) {
            this.spawnLaunchParticles();
        }
    }

    /**
     * 客户端位置预测。
     * <p>
     * 玩家坐在火箭上时，相机直接跟随火箭位置；如果只依赖每 tick 到达的服务端
     * 位置包，网络抖动（延迟、乱序、丢包）会表现为横向飞行时偶尔一顿。
     * 这里用与服务端相同的“机头方向 × 等级速度”在客户端继续推进，并每 tick
     * 朝最近一次服务端位置修正 20%，既保持流畅，又不会与服务器长期偏离。
     * <p>
     * 预测撞地时停止下钻，等待服务端发送爆炸/销毁，避免客户端把火箭插进地面。
     */
    private void predictAscent() {
        Vector3f nose = new Vector3f(0.0F, 1.0F, 0.0F)
                .rotate(this.getOrientation(1.0F));
        double speedPerTick = RocketFlightProfile.ascentSpeed(this.getTier()) / 20.0D;
        double stepX = nose.x * speedPerTick;
        double stepY = nose.y * speedPerTick;
        double stepZ = nose.z * speedPerTick;

        // 客户端预判：下落方向有地形时不再继续移动。
        if (stepY < 0.0D) {
            AABB swept = this.getBoundingBox().expandTowards(stepX, stepY, stepZ);
            for (var shape : this.level().getBlockCollisions(this, swept)) {
                if (!shape.isEmpty()) {
                    return;
                }
            }
        }

        double px = this.getX() + stepX;
        double py = this.getY() + stepY;
        double pz = this.getZ() + stepZ;

        if (this.hasServerPos) {
            double dx = this.serverPosX - px;
            double dy = this.serverPosY - py;
            double dz = this.serverPosZ - pz;
            double errorSq = dx * dx + dy * dy + dz * dz;
            if (errorSq > SERVER_SNAP_DISTANCE_SQR) {
                // 误差过大（传送/长时间卡顿）：直接吸附，避免慢慢飘回去。
                px = this.serverPosX;
                py = this.serverPosY;
                pz = this.serverPosZ;
            } else {
                px += dx * SERVER_CORRECTION;
                py += dy * SERVER_CORRECTION;
                pz += dz * SERVER_CORRECTION;
            }
        }

        this.setPos(px, py, pz);
        // 预测后立即把乘客放到新位置，减少相机比火箭慢一 tick 的感觉。
        for (Entity passenger : this.getPassengers()) {
            this.positionRider(passenger);
        }
    }

    /**
     * 二至三阶的 GC 助推器模型是四个正方向喷口（±X / ±Z，半径 1 格），
     * 不是四个斜角。四阶自定义模型则使用四个 45° 外置舱（半径 0.92，
     * 喷口中心约 0.6505 格）。粒子必须跟随这些真实喷口，而不是固定斜角。
     */
    private static final double[][] TIER2_BOOSTER_NOZZLES = {
            {1.0D, 0.0D}, {-1.0D, 0.0D},
            {0.0D, 1.0D}, {0.0D, -1.0D}
    };

    private static final double[][] TIER4_BOOSTER_NOZZLES = {
            {0.6505D, 0.6505D}, {-0.6505D, 0.6505D},
            {-0.6505D, -0.6505D}, {0.6505D, -0.6505D}
    };

    /** 中央发动机喷口底部：一二三阶为 0.125，四阶为 0.0625。 */
    private static final double CENTRAL_NOZZLE_Y = 0.125D;
    private static final double TIER4_CENTRAL_NOZZLE_Y = 0.0625D;
    /** 二至三阶助推器喷口底部：渲染偏移 1.0 + OBJ 底部 -0.375。 */
    private static final double BOOSTER_NOZZLE_Y = 0.625D;
    /** 四阶外置舱喷口底部：渲染偏移 0.0625 + 喷口起始 0.20。 */
    private static final double TIER4_BOOSTER_NOZZLE_Y = 0.20D;

    private boolean hasBoosters() {
        return this.getTier() >= RocketDestinations.TIER_2;
    }

    private double centralNozzleY() {
        return this.getTier() >= RocketDestinations.TIER_4
                ? TIER4_CENTRAL_NOZZLE_Y : CENTRAL_NOZZLE_Y;
    }

    private double boosterNozzleY() {
        return this.getTier() >= RocketDestinations.TIER_4
                ? TIER4_BOOSTER_NOZZLE_Y : BOOSTER_NOZZLE_Y;
    }

    private double[][] boosterNozzles() {
        return this.getTier() >= RocketDestinations.TIER_4
                ? TIER4_BOOSTER_NOZZLES : TIER2_BOOSTER_NOZZLES;
    }

    /**
     * 发射尾焰。完全按照 Galacticraft 的生成方式：
     * <p>
     * 只在客户端 tick 中生成，并以“上一 tick 的位置”作为基准。渲染器会在
     * 上一 tick 与当前 tick 之间做插值，上升速度越快，两个位置的差距越大；
     * 直接用当前 tick 坐标生成粒子，就会表现为粒子越来越高地飘到助推器上方。
     */
    private void spawnLaunchParticles() {
        int state = this.getState();
        if (state != STATE_COUNTDOWN && state != STATE_ASCENT) {
            return;
        }

        boolean launched = state == STATE_ASCENT;
        if (!launched) {
            // 与 Galacticraft 一致：倒计时初期按剩余时间稀释粒子。
            int particleChance = this.getTimer() >= 100 ? Math.abs(this.getTimer() / 100) : 1;
            if (particleChance > 1 && this.random.nextInt(particleChance) != 0) {
                return;
            }
        }

        // xo/yo/zo 是上一个 tick 的位置，等价于 Galacticraft 的
        // getX()/getY()/getZ() - getDeltaMovement()。
        // 同时使用上一 tick 的朝向（partialTicks = 0）旋转喷口位置，
        // 这样火箭俯仰/偏航/翻滚时尾焰仍会贴着真实喷口。
        Quaternionf orientation = this.getOrientation(0.0F);
        double x = this.xo;
        double y = this.yo;
        double z = this.zo;

        Vector3f center = new Vector3f(0.0F, (float) this.centralNozzleY(), 0.0F)
                .rotate(orientation);
        this.spawnLaunchFlameAt(x + center.x, y + center.y, z + center.z,
                launched, orientation);

        if (!this.hasBoosters()) {
            return;
        }

        for (double[] offset : this.boosterNozzles()) {
            Vector3f nozzle = new Vector3f((float) offset[0],
                    (float) this.boosterNozzleY(), (float) offset[1]).rotate(orientation);
            this.spawnLaunchFlameAt(x + nozzle.x, y + nozzle.y, z + nozzle.z,
                    launched, orientation);
        }
    }

    /**
     * 在单个喷口处生成与 Galacticraft 相同的火焰粒子簇。
     * 局部偏移和喷流方向都随火箭姿态旋转。
     */
    private void spawnLaunchFlameAt(double x, double y, double z,
                                    boolean launched, Quaternionf orientation) {
        if (launched) {
            Vector3f exhaust = new Vector3f(0.0F, -1.0F, 0.0F).rotate(orientation);
            // LAUNCH_FLAME_LAUNCHED：8 个粒子，速度沿火箭轴向向下。
            this.addLaunchFlame(ModParticleTypes.LAUNCH_FLAME_LAUNCHED.get(),
                    x, y, z,
                    0.4F - (float) (this.random.nextDouble() / 10.0D),
                    0.4F - (float) (this.random.nextDouble() / 10.0D),
                    exhaust, orientation);
            this.addLaunchFlame(ModParticleTypes.LAUNCH_FLAME_LAUNCHED.get(),
                    x, y, z,
                    -0.4F + (float) (this.random.nextDouble() / 10.0D),
                    0.4F - (float) (this.random.nextDouble() / 10.0D),
                    exhaust, orientation);
            this.addLaunchFlame(ModParticleTypes.LAUNCH_FLAME_LAUNCHED.get(),
                    x, y, z,
                    -0.4F + (float) (this.random.nextDouble() / 10.0D),
                    -0.4F + (float) (this.random.nextDouble() / 10.0D),
                    exhaust, orientation);
            this.addLaunchFlame(ModParticleTypes.LAUNCH_FLAME_LAUNCHED.get(),
                    x, y, z,
                    0.4F - (float) (this.random.nextDouble() / 10.0D),
                    -0.4F + (float) (this.random.nextDouble() / 10.0D),
                    exhaust, orientation);
            this.addLaunchFlame(ModParticleTypes.LAUNCH_FLAME_LAUNCHED.get(),
                    x, y, z, 0.0F, 0.0F, exhaust, orientation);
            this.addLaunchFlame(ModParticleTypes.LAUNCH_FLAME_LAUNCHED.get(),
                    x, y, z, 0.4F, 0.0F, exhaust, orientation);
            this.addLaunchFlame(ModParticleTypes.LAUNCH_FLAME_LAUNCHED.get(),
                    x, y, z, 0.0F, 0.4F, exhaust, orientation);
            this.addLaunchFlame(ModParticleTypes.LAUNCH_FLAME_LAUNCHED.get(),
                    x, y, z, 0.0F, -0.4F, exhaust, orientation);
        } else if (this.tickCount % 2 == 0) {
            // LAUNCH_FLAME：4 个粒子，随机水平速度，和 Galacticraft 的点火阶段一致。
            Vector3f velocity = new Vector3f(
                    (float) (this.random.nextDouble() / 2.0D - 0.25D), 0.0F,
                    (float) (this.random.nextDouble() / 2.0D - 0.25D)).rotate(orientation);
            this.addLaunchFlame(ModParticleTypes.LAUNCH_FLAME.get(),
                    x, y, z,
                    0.4F - (float) (this.random.nextDouble() / 10.0D),
                    0.4F - (float) (this.random.nextDouble() / 10.0D),
                    velocity, orientation);
            this.addLaunchFlame(ModParticleTypes.LAUNCH_FLAME.get(),
                    x, y, z,
                    -0.4F + (float) (this.random.nextDouble() / 10.0D),
                    0.4F - (float) (this.random.nextDouble() / 10.0D),
                    velocity, orientation);
            this.addLaunchFlame(ModParticleTypes.LAUNCH_FLAME.get(),
                    x, y, z,
                    -0.4F + (float) (this.random.nextDouble() / 10.0D),
                    -0.4F + (float) (this.random.nextDouble() / 10.0D),
                    velocity, orientation);
            this.addLaunchFlame(ModParticleTypes.LAUNCH_FLAME.get(),
                    x, y, z,
                    0.4F - (float) (this.random.nextDouble() / 10.0D),
                    -0.4F + (float) (this.random.nextDouble() / 10.0D),
                    velocity, orientation);
        }
    }

    /**
     * 按火箭局部坐标生成一个火焰粒子，再旋转到世界坐标。
     */
    private void addLaunchFlame(SimpleParticleType type, double x, double y, double z,
                                float localX, float localZ,
                                Vector3f velocity, Quaternionf orientation) {
        Vector3f offset = new Vector3f(localX, 0.0F, localZ).rotate(orientation);
        this.level().addParticle(type,
                x + offset.x, y + offset.y, z + offset.z,
                velocity.x, velocity.y, velocity.z);
    }

    /**
     * 上升阶段接收服务端位置但不直接应用，交由 {@link #predictAscent()} 平滑推进；
     * 其它状态（轨道、漂流、停靠）仍使用原版插值。
     */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (this.level().isClientSide() && this.getState() == STATE_ASCENT) {
            this.serverPosX = x;
            this.serverPosY = y;
            this.serverPosZ = z;
            this.hasServerPos = true;
            // 位置由客户端预测；旋转仍以服务端为准。
            this.setYRot(yRot);
            this.setXRot(xRot);
            return;
        }
        super.lerpTo(x, y, z, yRot, xRot, steps);
    }
    //endregion
    //region 交互与骑乘
    @Override
    public @NotNull InteractionResult interact(@NotNull Player player, @NotNull InteractionHand hand) {
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (this.getState() != STATE_IDLE) {
            player.displayClientMessage(
                    Component.translatable("message.newgc.rocket.busy"), true);
            return InteractionResult.CONSUME;
        }

        // 潜行右键：点火
        if (player.isSecondaryUseActive()) {
            if (player instanceof ServerPlayer serverPlayer) {
                RocketLaunchService.LaunchResult result =
                        RocketLaunchService.request(serverPlayer, this);
                if (result == RocketLaunchService.LaunchResult.LAUNCHED) {
                    serverPlayer.displayClientMessage(
                            Component.translatable("message.newgc.rocket.countdown",
                                    COUNTDOWN_TICKS / 20), true);
                } else if (result == RocketLaunchService.LaunchResult.FAILED) {
                    serverPlayer.displayClientMessage(
                            Component.translatable("message.newgc.rocket.need_pad"), true);
                }
            }
            return InteractionResult.CONSUME;
        }

        // 普通右键：登乘
        if (this.getPassengers().isEmpty()) {
            return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        return InteractionResult.PASS;
    }

    /**
     * 左键点击火箭：直接拆成掉落物（火箭物品 + 储物舱全部内容）。
     */
    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        if (this.level().isClientSide()) {
            return true;
        }
        if (!(source.getEntity() instanceof Player player)) {
            return false;
        }
        if (!this.isRemoved()) {
            player.displayClientMessage(
                    Component.translatable("message.newgc.rocket.destroyed"), true);
            this.breakIntoDrop();
        }
        return true;
    }

    /**
     * 拆除火箭：弹出乘客，掉落火箭物品与储物舱内容。
     */
    public void breakIntoDrop() {
        this.ejectPassengers();
        this.dropCargo();
        if (this.level() instanceof ServerLevel serverLevel) {
            Block.popResource(serverLevel, this.blockPosition(),
                    new ItemStack(this.getDropItem()));
        }
        this.discard();
    }

    @Override
    protected void addPassenger(@NotNull Entity passenger) {
        super.addPassenger(passenger);
        if (!this.level().isClientSide() && passenger instanceof Player player) {
            this.disableFlight(player);
            player.displayClientMessage(
                    Component.translatable("message.newgc.rocket.boarded"), true);
        }
    }

    @Override
    protected void removePassenger(@NotNull Entity passenger) {
        super.removePassenger(passenger);
        if (!this.level().isClientSide() && passenger instanceof Player player) {
            this.restoreFlight(player);
        }
    }

    /**
     * 登乘期间禁用创造/旁观飞行，避免玩家按空格直接脱离火箭。
     */
    private void disableFlight(Player player) {
        if (player.getAbilities().mayfly || player.getAbilities().flying) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
    }

    /**
     * 下船后恢复创造/旁观玩家的飞行权限。
     */
    private void restoreFlight(Player player) {
        if ((player.isCreative() || player.isSpectator()) && !player.getAbilities().mayfly) {
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        }
    }

    private void enforceNoFlight() {
        if (this.getPassengers().isEmpty()) {
            return;
        }
        for (Entity passenger : this.getPassengers()) {
            if (passenger instanceof Player player) {
                this.disableFlight(player);
            }
        }
    }

    /**
     * 下火箭时把玩家放到机身侧面，而不是沿用骑乘位置（火箭顶部）。
     */
    @Override
    public @NotNull Vec3 getDismountLocationForPassenger(@NotNull LivingEntity passenger) {
        float yaw = this.getYRot() * Mth.DEG_TO_RAD;
        double side = 1.3D;
        return new Vec3(
                this.getX() + Math.cos(yaw) * side,
                this.getY(),
                this.getZ() + Math.sin(yaw) * side);
    }

    @Override
    protected void positionRider(@NotNull Entity passenger, Entity.@NotNull MoveFunction moveFunction) {
        // 乘客固定在火箭中心上方，不随俯仰/翻滚旋转。
        // 之前用 getOrientation() 旋转座位偏移，火箭转向时乘客（以及第三人称相机）
        // 会以 2.3 格为半径绕机身快速摆动，表现为剧烈抖动；固定偏移即可彻底消除。
        moveFunction.accept(passenger,
                this.getX(), this.getY() + 2.3D, this.getZ());
    }

    @Override
    protected boolean canAddPassenger(@NotNull Entity passenger) {
        return this.getPassengers().isEmpty();
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        // 有乘客时关闭自身碰撞，避免把骑乘者挤出火箭
        return this.getPassengers().isEmpty();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 65536.0D;
    }
    //endregion

    //region 存档
    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        tag.putInt("RocketState", this.getState());
        tag.putInt("RocketTier", this.getTier());
        tag.putInt("RocketTimer", this.getTimer());
        tag.putInt("FlightTicks", this.flightTicks);
        tag.putDouble("StartY", this.getStartY());
        tag.putFloat("RocketRoll", this.getZRot());
        if (this.originDimension != null) {
            tag.putString("OriginDimension", this.originDimension.location().toString());
            tag.putDouble("OriginX", this.originX);
            tag.putDouble("OriginY", this.originY);
            tag.putDouble("OriginZ", this.originZ);
        }
        if (this.launchPadPos != null) {
            tag.putLong("LaunchPad", this.launchPadPos.asLong());
        }
        ContainerHelper.saveAllItems(tag, this.cargo.getItems(), this.registryAccess());

        tag.putInt("RocketFuel", this.fuel);
        CompoundTag fuelTankTag = new CompoundTag();
        ContainerHelper.saveAllItems(fuelTankTag, this.fuelTank.getItems(), this.registryAccess());
        tag.put("FuelTank", fuelTankTag);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        this.setState(tag.getInt("RocketState"));
        this.setTier(tag.contains("RocketTier")
                ? tag.getInt("RocketTier") : RocketDestinations.TIER_1);
        this.setTimer(tag.getInt("RocketTimer"));
        this.flightTicks = tag.getInt("FlightTicks");
        this.setStartY(tag.getDouble("StartY"));
        this.setZRot(tag.getFloat("RocketRoll"));
        this.zRotO = this.getZRot();
        if (tag.contains("OriginDimension")) {
            ResourceLocation originId = ResourceLocation.tryParse(tag.getString("OriginDimension"));
            if (originId != null) {
                this.setOrigin(ResourceKey.create(Registries.DIMENSION, originId),
                        tag.getDouble("OriginX"),
                        tag.getDouble("OriginY"),
                        tag.getDouble("OriginZ"));
            }
        }
        if (tag.contains("LaunchPad")) {
            this.launchPadPos = BlockPos.of(tag.getLong("LaunchPad"));
        }
        ContainerHelper.loadAllItems(tag, this.cargo.getItems(), this.registryAccess());

        if (tag.contains("FuelTank")) {
            ContainerHelper.loadAllItems(tag.getCompound("FuelTank"),
                    this.fuelTank.getItems(), this.registryAccess());
        }
        this.fuel = tag.contains("RocketFuel")
                ? Mth.clamp(tag.getInt("RocketFuel"), 0, FUEL_CAPACITY)
                : FUEL_CAPACITY;

        this.noPhysics = this.getState() == STATE_ASCENT
                || this.getState() == STATE_ORBIT
                || this.getState() == STATE_DRIFT;
    }
    //endregion
}
