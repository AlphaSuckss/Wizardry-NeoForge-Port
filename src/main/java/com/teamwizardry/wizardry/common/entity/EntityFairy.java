package com.teamwizardry.wizardry.common.entity;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.EntitySelector;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.entity.fairy.FairyData;
import com.teamwizardry.wizardry.api.entity.fairy.fairytasks.FairyTaskController;
import com.teamwizardry.wizardry.api.entity.fairy.fairytasks.FairyTaskRegistry;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.common.entity.ai.FairyMoveHelper;
import com.teamwizardry.wizardry.common.entity.ai.WizardryFlyablePathNavigator;
import com.teamwizardry.wizardry.common.network.PacketExplode;
import com.teamwizardry.wizardry.init.ModEntities;
import com.teamwizardry.wizardry.init.ModItems;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.network.NetworkRegistry;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class EntityFairy extends TamableAnimal implements FlyingAnimal {
	private static final EntityDataAccessor<ItemStack> DATA_HELD_ITEM = SynchedEntityData.defineId(EntityFairy.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<CompoundTag> DATA_FAIRY = SynchedEntityData.defineId(EntityFairy.class, EntityDataSerializers.COMPOUND_TAG);
	private static final EntityDataAccessor<CompoundTag> DATA_LOOK_TARGET = SynchedEntityData.defineId(EntityFairy.class, EntityDataSerializers.COMPOUND_TAG);
	private static final EntityDataAccessor<Optional<UUID>> DATA_CHAINED_FAIRY = SynchedEntityData.defineId(EntityFairy.class, EntityDataSerializers.OPTIONAL_UUID);

	public final FairyTaskController fairyTaskController = new FairyTaskController();
	private boolean moving = false;
	@Nullable
	public Vec3 currentTarget = null;
	@Nullable
	private Direction direction = Direction.UP;
	private int steps;
	private Vec3 targetDelta = Vec3.ZERO;
	private boolean stunned = false;
	@Nullable
	public BlockPos originPos = null, targetPos = null;

	public EntityFairy(EntityType<? extends EntityFairy> type, Level level) {
		super(type, level);
		xpReward = 5;
		moveControl = new FairyMoveHelper(this);
		if (!level.isClientSide) {
			setDataFairy(new FairyData());
			getAttribute(Attributes.FLYING_SPEED).setBaseValue(RandUtil.nextDouble(2, 3));
		}
	}

	public EntityFairy(Level level, FairyData fairyData) {
		this(ModEntities.FAIRY, level);
		setDataFairy(fairyData);
		if (fairyData.isDepressed) setInvulnerable(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1).add(Attributes.FLYING_SPEED, 2.5).add(Attributes.MOVEMENT_SPEED, 1).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.ATTACK_DAMAGE, 3);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_FAIRY, new CompoundTag());
		builder.define(DATA_LOOK_TARGET, new CompoundTag());
		builder.define(DATA_HELD_ITEM, ItemStack.EMPTY);
		builder.define(DATA_CHAINED_FAIRY, Optional.empty());
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (DATA_FAIRY.equals(key)) refreshDimensions();
	}

	@Override
	public EntityDimensions getDefaultDimensions(Pose pose) {
		FairyData data = getDataFairy();
		return super.getDefaultDimensions(pose).scale(data != null && data.wasTamperedWith ? 0.2f : 1);
	}

	@Nullable
	public Vec3 getLookTarget() {
		return readVec(entityData.get(DATA_LOOK_TARGET), "look_target");
	}

	public void setLookTarget(@Nullable Vec3 lookTarget) {
		if (lookTarget == null) return;
		CompoundTag compound = new CompoundTag();
		writeVec(compound, "look_target", lookTarget);
		entityData.set(DATA_LOOK_TARGET, compound);
	}

	@Nullable
	public UUID getChainedFairy() {
		return entityData.get(DATA_CHAINED_FAIRY).orElse(null);
	}

	public void setChainedFairy(@Nullable UUID uuid) {
		entityData.set(DATA_CHAINED_FAIRY, Optional.ofNullable(uuid));
	}

	/** What is in the entity data, read once. */
	private CompoundTag fairyTag;
	private FairyData fairyData;

	/** Only to be read. Changes need {@link #setDataFairy}. */
	@Nullable
	public FairyData getDataFairy() {
		CompoundTag compound = entityData.get(DATA_FAIRY);
		if (compound != fairyTag) {
			fairyData = compound.isEmpty() ? null : FairyData.deserialize(compound);
			fairyTag = compound;
		}
		return fairyData;
	}

	public void setDataFairy(@Nullable FairyData fairy) {
		if (fairy != null) entityData.set(DATA_FAIRY, fairy.serializeNBT());
	}

	public ItemStack getDataHeldItem() {
		return entityData.get(DATA_HELD_ITEM);
	}

	public void setDataHeldItem(ItemStack stack) {
		entityData.set(DATA_HELD_ITEM, stack, true);
	}

	private boolean isDepressed() {
		FairyData data = getDataFairy();
		return data != null && data.isDepressed;
	}

	@Nullable
	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
		return null;
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return false;
	}

	@Override
	public boolean canMate(Animal other) {
		return false;
	}

	@Override
	public boolean doHurtTarget(Entity entity) {
		return !(entity instanceof EntityUnicorn) && isTame() && super.doHurtTarget(entity);
	}

	@Override
	public boolean isFlying() {
		return !onGround();
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new AvoidEntityGoal<>(this, Player.class, player -> !isTame() && !isDepressed(), 16, 2, 3, EntitySelector.NO_CREATIVE_OR_SPECTATOR::test));
		goalSelector.addGoal(0, new AvoidEntityGoal<>(this, EntityUnicorn.class, unicorn -> !isDepressed(), 16, 2, 3, unicorn -> true));
		goalSelector.addGoal(0, new AvoidEntityGoal<>(this, EntitySpiritWight.class, wight -> !isDepressed(), 16, 2, 3, wight -> true));
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new WizardryFlyablePathNavigator(this, level);
	}

	@Override
	protected void doPush(Entity entity) {
		if (getHealth() > 0 && entity instanceof LivingEntity living) {
			if (entity instanceof EntityFairy) return;
			living.setDeltaMovement(living.getDeltaMovement().add(0, 0.1, 0));
			living.setLastHurtByMob(this);
		}
		entity.fallDistance = 0;
	}

	@Override
	public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
		return false;
	}

	/** Fairies cannot move near someone who holds a fairy bell. */
	private boolean isNearBell() {
		AABB area = getBoundingBox().inflate(5);
		for (Player player : level().players()) if (player.isHolding(ModItems.FAIRY_BELL) && player.getBoundingBox().intersects(area)) return true;
		return false;
	}

	public void flyTo(BlockPos pos) {
		flyTo(Vec3.atCenterOf(pos));
	}

	public void flyTo(Vec3 to) {
		currentTarget = to;
		moving = true;
		for (Direction facing : Direction.values())
			if (level().isEmptyBlock(blockPosition().relative(facing))) {
				selectNextMoveDirection(facing.getAxis());
				return;
			}
	}

	public boolean isMoving() {
		return moving;
	}

	@Override
	public void tick() {
		if (!level().isClientSide && (tickCount + getId()) % 5 == 0) stunned = isNearBell();
		super.tick();
		setNoGravity(true);
		fallDistance = 0;
		if (isRemoved()) return;

		FairyData data = getDataFairy();
		if (data == null) return;

		if (data.isDepressed) {
			Vec3 lookTarget = getLookTarget();
			if (lookTarget != null && !moving) getLookControl().setLookAt(lookTarget.x, lookTarget.y, lookTarget.z, 20, 20);
		}

		ProjectileUtil.rotateTowardsMovement(this, 0.5f);
		if (level().isClientSide) return;
		if (!isStunned()) fairyTaskController.tick(this);

		if (!getNavigation().isDone()) return;
		if (!data.isDepressed) getMoveControl().setWantedPosition(getX() + RandUtil.nextDouble(-32, 32), getY() + RandUtil.nextDouble(-32, 32), getZ() + RandUtil.nextDouble(-32, 32), 2);
		else if (moving && !isStunned()) fly();
	}

	/** Moves towards the target in straight lines, the way shulker bullets do. */
	private void fly() {
		if (currentTarget == null) return;
		if (position().distanceTo(currentTarget) <= 0.5) {
			setPos(currentTarget);
			setDeltaMovement(Vec3.ZERO);
			targetDelta = Vec3.ZERO;
			moving = false;
			currentTarget = null;
			return;
		}

		targetDelta = new Vec3(Mth.clamp(targetDelta.x * 1.025, -1, 1), Mth.clamp(targetDelta.y * 1.025, -1, 1), Mth.clamp(targetDelta.z * 1.025, -1, 1));
		setDeltaMovement(getDeltaMovement().add(targetDelta.subtract(getDeltaMovement()).scale(0.2)));
		setPos(position().add(getDeltaMovement()));

		if (steps > 0 && --steps == 0) selectNextMoveDirection(direction == null ? null : direction.getAxis());
		if (direction == null) return;
		BlockPos pos = blockPosition();
		BlockPos target = BlockPos.containing(currentTarget);
		Direction.Axis axis = direction.getAxis();
		if (level().getBlockState(pos.relative(direction)).isRedstoneConductor(level(), pos.relative(direction)) || pos.get(axis) == target.get(axis)) selectNextMoveDirection(axis);
	}

	private void selectNextMoveDirection(@Nullable Direction.Axis last) {
		Vec3 to = currentTarget == null ? Vec3.atCenterOf(blockPosition().below()) : Vec3.atCenterOf(BlockPos.containing(currentTarget));
		Direction next = null;

		BlockHitResult obstacle = level().clip(new ClipContext(position(), position().add(getDeltaMovement().normalize()), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		if (obstacle.getType() == HitResult.Type.BLOCK && to.distanceToSqr(position()) >= 4) {
			BlockPos pos = blockPosition();
			BlockPos target = BlockPos.containing(to);
			List<Direction> free = new ArrayList<>();
			for (Direction.Axis axis : Direction.Axis.values()) {
				if (axis == last || pos.get(axis) == target.get(axis)) continue;
				Direction side = Direction.fromAxisAndDirection(axis, pos.get(axis) < target.get(axis) ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
				if (level().isEmptyBlock(pos.relative(side))) free.add(side);
			}
			if (free.isEmpty()) {
				next = Direction.getRandom(random);
				for (int i = 5; !level().isEmptyBlock(pos.relative(next)) && i > 0; --i) next = Direction.getRandom(random);
			} else next = free.get(random.nextInt(free.size()));
			to = position().add(Vec3.atLowerCornerOf(next.getNormal()));
		}

		direction = next;
		targetDelta = to.subtract(position()).normalize().scale(0.15);
		hasImpulse = true;
		steps = 10;
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		ItemStack held = player.getItemInHand(hand);
		if (held.is(ModItems.JAR_ITEM) && ItemMod.getVariant(held) == 0) {
			if (!level().isClientSide) putInJar(held, player);
			return InteractionResult.sidedSuccess(level().isClientSide);
		}
		if (held.isEmpty() || held.is(ModItems.FAIRY_BELL)) return super.mobInteract(player, hand);
		if (!level().isClientSide) {
			ResourceLocation task = FairyTaskRegistry.getAcceptableTask(held, this);
			if (!task.equals(FairyTaskRegistry.IDLE_TASK)) {
				fairyTaskController.setTask(this, task);
				playSound(ModSounds.POSITIVE_LIGHT_TWINKLE, 1, RandUtil.nextFloat());
				held.consume(1, player);
			} else playSound(ModSounds.NEGATIVELY_PITCHED_BREATHE_PUHH, 1, RandUtil.nextFloat());
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	private void dropHeldItem() {
		if (getDataHeldItem().isEmpty()) return;
		spawnAtLocation(getDataHeldItem().copy());
		setDataHeldItem(ItemStack.EMPTY);
	}

	private void putInJar(ItemStack stack, Player player) {
		FairyData data = getDataFairy();
		if (data == null) return;
		stack.shrink(1);
		ItemStack jar = new ItemStack(ModItems.JAR_ITEM);
		ItemMod.setVariant(jar, 2);
		CompoundTag inJar = data.serializeNBT();
		inJar.putBoolean("tampered_with", true);
		NBTHelper.setTag(jar, "fairy", inJar);
		dropHeldItem();
		if (!player.addItem(jar)) player.drop(jar, false);
		discard();
	}

	@Override
	public void die(DamageSource cause) {
		FairyData data = getDataFairy();
		if (!level().isClientSide) dropHeldItem();
		if (!level().isClientSide && data != null) {
			if (data.isDepressed) {
				ItemStack stack = new ItemStack(ModItems.FAIRY_ITEM);
				NBTHelper.setTag(stack, "fairy", data.serializeNBT());
				ItemEntity item = new ItemEntity(level(), getX(), getY(), getZ(), stack);
				item.setPickUpDelay(20);
				item.setUnlimitedLifetime();
				level().addFreshEntity(item);
				discard();
				return;
			}
			PacketHandler.NETWORK.sendToAllAround(new PacketExplode(position().add(0, 0.25, 0), data.primaryColor, data.secondaryColor, 0.5, 0.5, RandUtil.nextInt(100, 200), 75, 25, true), new NetworkRegistry.TargetPoint(level(), position(), 256));
		}
		super.die(cause);
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.SUBTLE_MAGIC_BOOK_GLINT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.SUBTLE_MAGIC_BOOK_GLINT;
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
		spawnAtLocation(new ItemStack(ModItems.FAIRY_DUST), RandUtil.nextFloat());
		spawnAtLocation(new ItemStack(ModItems.FAIRY_WINGS), RandUtil.nextFloat());
	}

	public boolean isStunned() {
		return stunned;
	}

	@Nullable
	private static Vec3 readVec(CompoundTag tag, String name) {
		return tag.contains(name + "_x") ? new Vec3(tag.getDouble(name + "_x"), tag.getDouble(name + "_y"), tag.getDouble(name + "_z")) : null;
	}

	private static void writeVec(CompoundTag tag, String name, @Nullable Vec3 vec) {
		if (vec == null) return;
		tag.putDouble(name + "_x", vec.x);
		tag.putDouble(name + "_y", vec.y);
		tag.putDouble(name + "_z", vec.z);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag compound) {
		super.readAdditionalSaveData(compound);
		if (compound.contains("fairy")) setDataFairy(FairyData.deserialize(compound.getCompound("fairy")));
		setDataHeldItem(ItemStack.parseOptional(registryAccess(), compound.getCompound("held_item")));
		if (compound.hasUUID("chained_fairy")) setChainedFairy(compound.getUUID("chained_fairy"));
		setLookTarget(readVec(compound, "look_target"));
		currentTarget = readVec(compound, "current_target");
		if (compound.contains("origin")) originPos = BlockPos.of(compound.getLong("origin"));
		if (compound.contains("target")) targetPos = BlockPos.of(compound.getLong("target"));
		moving = compound.getBoolean("moving");
		stunned = compound.getBoolean("stunned");
		ResourceLocation task = ResourceLocation.tryParse(compound.getString("fairy_task"));
		if (compound.contains("fairy_task") && task != null) fairyTaskController.setTask(this, task);
		if (compound.contains("direction")) direction = Direction.from3DDataValue(compound.getInt("direction"));
	}

	@Override
	public void addAdditionalSaveData(CompoundTag compound) {
		super.addAdditionalSaveData(compound);
		compound.put("fairy", entityData.get(DATA_FAIRY).copy());
		compound.put("held_item", getDataHeldItem().saveOptional(registryAccess()));
		if (getChainedFairy() != null) compound.putUUID("chained_fairy", getChainedFairy());
		writeVec(compound, "look_target", getLookTarget());
		writeVec(compound, "current_target", currentTarget);
		if (originPos != null) compound.putLong("origin", originPos.asLong());
		if (targetPos != null) compound.putLong("target", targetPos.asLong());
		compound.putBoolean("moving", moving);
		compound.putBoolean("stunned", stunned);
		compound.putString("fairy_task", fairyTaskController.getLocation().toString());
		if (direction != null) compound.putInt("direction", direction.get3DDataValue());
	}
}
