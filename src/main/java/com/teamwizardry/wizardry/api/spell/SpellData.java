package com.teamwizardry.wizardry.api.spell;

import java.util.HashSet;
import com.teamwizardry.wizardry.Wizardry;
import com.google.common.collect.ArrayListMultimap;
import com.teamwizardry.wizardry.api.capability.player.mana.IManaCapability;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaCapabilityProvider;
import com.teamwizardry.wizardry.api.spell.ProcessData.DataType;
import com.teamwizardry.wizardry.api.spell.SpellDataTypes.BlockSet;
import com.teamwizardry.wizardry.api.spell.SpellDataTypes.BlockStateCache;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeModifier;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry.Attribute;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.attribute.Operation;
import com.teamwizardry.wizardry.lib.features.saving.NBTSerializable;
import com.teamwizardry.wizardry.lib.features.saving.Savable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.*;
import java.util.Map.Entry;

import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.BLOCK_HIT;

/**
 * Created by Demoniaque.
 */
@Savable
@SuppressWarnings("rawtypes")
public class SpellData implements NBTSerializable<CompoundTag> {

	private static HashMap<String, DataField<?>> availableFields = new HashMap<>();

	private final HashMap<DataField<?>, Object> data = new HashMap<>();

	/**
	 * A map holding cast time modifiers
	 */
	// TODO: It is mutable. Move to SpellData.
	private HashMap<Attribute, ArrayListMultimap<Operation, AttributeModifier>> castTimeModifiers = new HashMap<>();

	public static <T> DataField<T> constructField(String key, Class<T> type) {
		DataField<T> field = new DataField<T>(key, type);
		availableFields.put(key, field);
		return field;
	}

	static Collection<DataField<?>> getAllAvailableFields() {
		return Collections.unmodifiableCollection(availableFields.values());
	}

	public void addAllData(HashMap<DataField<?>, Object> data) {
		this.data.putAll(data);
	}

	/** Null removes the value. */
	public <T> void addData(DataField<T> key, @Nullable T value) {
		if (value == null) this.data.remove(key);
		else this.data.put(key, value);
	}

	public <T> void removeData(DataField<T> key) {
		this.data.remove(key);
	}

	public static SpellData deserializeData(CompoundTag compound) {
		SpellData data = new SpellData();
		data.deserializeNBT(compound);
		return data;
	}

	public <T> T getDataWithFallback(DataField<T> key, T fallback) {
		T value = getData(key);
		return value != null ? value : fallback;
	}

	public <T> boolean hasData(DataField<T> key) {
		return data.get(key) != null;
	}

	public void processTrace(HitResult trace, @Nullable Vec3 fallback) {

		if (trace instanceof EntityHitResult)
			processEntity(((EntityHitResult) trace).getEntity(), false);
		else if (trace.getType() == HitResult.Type.BLOCK)
			processBlock(((BlockHitResult) trace).getBlockPos(), ((BlockHitResult) trace).getDirection(), trace.getLocation());
		else {
			Vec3 vec = trace.getLocation() == null ? fallback : trace.getLocation();

			if (vec == null) return;
			processBlock(BlockPos.containing(vec), null, vec);
		}
	}

	public void processTrace(HitResult trace) {
		processTrace(trace, null);
	}

	@Nullable
	@SuppressWarnings("unchecked")
	public <T> T getData(DataField<T> key) {
		Object value = data.get(key);
		if (key.getDataType().isInstance(value))
			return (T) value;
		return null;
	}

	@Nullable
	public Vec3 getOriginWithFallback(Level world) {
		Vec3 origin = getData(DefaultKeys.ORIGIN);
		if (origin == null) {
			Entity caster = getCaster(world);
			if (caster == null) {
				Vec3 target = getData(DefaultKeys.TARGET_HIT);
				if (target == null) {
					BlockPos pos = getData(BLOCK_HIT);
					if (pos == null) {
						Entity victim = getVictim(world);
						if (victim == null) {
							return null;
						} else return victim.position().add(0, victim.getBbHeight() / 2.0, 0);
					} else return Vec3.atLowerCornerOf(pos).add(0.5, 0.5, 0.5);
				} else return target;
			} else return caster.position().add(0, caster.getBbHeight() / 2.0, 0);
		} else return origin;
	}

	@Nullable
	public Vec3 getOrigin(Level world) {
		Vec3 origin = getData(DefaultKeys.ORIGIN);
		if (origin == null) {
			Entity caster = getCaster(world);
			if (caster == null) {
				return null;
			} else return caster.position().add(0, caster.getBbHeight() / 2.0, 0);
		} else return origin;
	}

	@Nullable
	public Vec3 getTargetWithFallback(Level world) {
		Vec3 target = getData(DefaultKeys.TARGET_HIT);
		if (target == null) {
			BlockPos pos = getData(BLOCK_HIT);
			if (pos == null) {
				Entity victim = getVictim(world);
				if (victim == null) {
					Vec3 origin = getData(DefaultKeys.ORIGIN);
					if (origin == null) {
						Entity caster = getCaster(world);
						if (caster == null) {
							return null;
						} else return caster.position().add(0, caster.getBbHeight() / 2.0, 0);
					}
					return origin;
				} else return victim.position().add(0, victim.getBbHeight() / 2.0, 0);
			} else return Vec3.atLowerCornerOf(pos).add(0.5, 0.5, 0.5);
		}
		return target;
	}

	@Nullable
	public BlockPos getTargetPos() {
		return getData(BLOCK_HIT);
	}

	@Nullable
	public Direction getFaceHit() {
		return getData(DefaultKeys.FACE_HIT);
	}

	@Nullable
	public Vec3 getTarget(Level world) {
		Vec3 target = getData(DefaultKeys.TARGET_HIT);
		if (target == null) {
			BlockPos pos = getData(BLOCK_HIT);
			if (pos == null) {
				Entity victim = getVictim(world);
				if (victim == null) {
					return null;
				} else return victim.position().add(0, victim.getBbHeight() / 2.0, 0);
			} else return Vec3.atLowerCornerOf(pos).add(0.5, 0.5, 0.5);
		}
		return target;
	}

	@Nullable
	public Entity getCaster(Level world) {
		return world.getEntity(getDataWithFallback(DefaultKeys.CASTER, -1));
	}

	@Nullable
	public Entity getVictim(Level world) {
		return world.getEntity(getDataWithFallback(DefaultKeys.ENTITY_HIT, -1));
	}

	@Nullable
	public IManaCapability getCapability(Level world) {
		IManaCapability capability = getData(DefaultKeys.CAPABILITY);
		if (capability == null) {
			Entity caster = getCaster(world);
			if (caster == null) {
				return null;
			} else return ManaCapabilityProvider.getCap(caster);
		} else return capability;
	}

	public float getPitch() {
		return getDataWithFallback(DefaultKeys.PITCH, 0f);
	}

	public float getYaw() {
		return getDataWithFallback(DefaultKeys.YAW, 0f);
	}

	public HitResult.Type getHitType(Level world) {
		if (getVictim(world) == null) {
			Vec3 vec = getTarget(world);
			if (vec == null) {
				return HitResult.Type.MISS;
			} else return HitResult.Type.BLOCK;
		} else return HitResult.Type.ENTITY;
	}

	@Nullable
	public Vec3 getOriginHand(Level world) {
		Vec3 trueOrigin = getOriginWithFallback(world);
		if (trueOrigin == null) return null;
		float offX = 0.5f * (float) Math.sin(Math.toRadians(-90.0f - getYaw()));
		float offZ = 0.5f * (float) Math.cos(Math.toRadians(-90.0f - getYaw()));
		return new Vec3(offX, 0, offZ).add(trueOrigin);
	}

	public void processBlock(@Nullable BlockPos pos, @Nullable Direction facing, @Nullable Vec3 targetHit) {
		if (pos == null && targetHit != null) pos = BlockPos.containing(targetHit);
		if (targetHit == null && pos != null) targetHit = Vec3.atLowerCornerOf(pos).add(0.5, 0.5, 0.5);

		// Or the spell would go on hitting whoever it hit before.
		removeData(DefaultKeys.ENTITY_HIT);
		addData(BLOCK_HIT, pos);
		addData(DefaultKeys.TARGET_HIT, targetHit);
		addData(DefaultKeys.FACE_HIT, facing);
	}

	public void processEntity(Entity entity, boolean asCaster) {
		if (asCaster) {
			addData(DefaultKeys.ORIGIN, entity.position().add(0, entity.getEyeHeight(), 0));
			addData(DefaultKeys.CASTER, entity.getId());
			addData(DefaultKeys.YAW, entity.getYRot());
			addData(DefaultKeys.PITCH, entity.getXRot());
			addData(DefaultKeys.LOOK, entity.getViewVector(0));
			addData(DefaultKeys.CAPABILITY, ManaCapabilityProvider.getCap(entity));
		} else {
			removeData(DefaultKeys.FACE_HIT);
			addData(DefaultKeys.TARGET_HIT, entity.position().add(0, entity.getBbHeight() / 2.0, 0));
			addData(DefaultKeys.BLOCK_HIT, entity.blockPosition());
			addData(DefaultKeys.ENTITY_HIT, entity.getId());
		}
	}

	public SpellData copy() {
		SpellData spell = new SpellData();
		spell.addAllData(data);
		// Everything else in here never changes.
		spell.data.replaceAll((key, value) -> {
			if (value instanceof Tag tag) return tag.copy();
			if (value instanceof BlockSet set) return new BlockSet(new HashSet<>(set.getBlockSet()));
			if (value instanceof BlockStateCache cache) return new BlockStateCache(new HashMap<>(cache.getBlockStateCache()));
			return value;
		});
		return spell;
	}

	@Override
	public void deserializeNBT(CompoundTag nbt) {
		for (String key : nbt.getAllKeys()) {
			DataField<?> field = availableFields.get(key);
			if (field != null) {
				try {
					Object value = field.getDataTypeProcess().deserialize(nbt.get(key));
					if (value != null) data.put(field, value);
				} catch (RuntimeException e) {
					Wizardry.LOGGER.debug("Skipped bad spell data {}", key, e);
				}
			}
		}
	}

	@Override
	public CompoundTag serializeNBT() {
		CompoundTag compound = new CompoundTag();
		for (Entry<DataField<?>, Object> entry : data.entrySet()) {
			Tag nbtClass = entry.getKey().getDataTypeProcess().serialize(entry.getValue());
			compound.put(entry.getKey().getFieldName(), nbtClass);
		}

		return compound;
	}

	/** What the client needs to show the spell. */
	public CompoundTag serializeForClient() {
		CompoundTag compound = serializeNBT();
		compound.remove(DefaultKeys.CAPABILITY.getFieldName());
		compound.remove(DefaultKeys.COMPOUND.getFieldName());
		return compound;
	}

	@Override
	public String toString() {
		return "SpellData{" +
				"data=" + data +
				'}';
	}

	////////////////////

	public void processCastTimeModifiers(Entity entity, SpellRing spellRing) {
		// The data is used again for every ring and every tick of a lingering spell.
		castTimeModifiers.clear();
		List<AttributeModifier> modifiers = SpellModifierRegistry.compileModifiers(entity, spellRing, this);
		for (AttributeModifier modifier : modifiers) {
			Attribute attribute = modifier.getAttribute();
			Operation operation = modifier.getOperation();

			ArrayListMultimap<Operation, AttributeModifier> operationMap = castTimeModifiers.get(attribute);
			if (operationMap == null)
				castTimeModifiers.put(attribute, operationMap = ArrayListMultimap.create());

			operationMap.put(operation, modifier);
		}
	}

	/**
	 * Get the value of the given attribute after being passed through any cast time modifiers.
	 *
	 * @param attribute The attribute you want. List in {@link AttributeRegistry} for default attributeModifiers.
	 * @param value     The initial value of the given attribute, given by the compiled value in standard use cases.
	 * @return The {@code double} potency of a modifier.
	 */
	public final float getCastTimeValue(Attribute attribute, float value) {
		ArrayListMultimap<Operation, AttributeModifier> operationMap = castTimeModifiers.get(attribute);
		if (operationMap == null)
			return value;

		for (Operation op : Operation.values())
			for (AttributeModifier modifier : operationMap.get(op))
				value = modifier.apply(value);

		return value;
	}

	////////////////////

	public static class DataField<E> {
		private final String fieldName;
		private final Class<E> dataType;
		private final int hash;
		private DataType lazy_dataTypeProcess = null;    // Lazy, because datatypes might not been initialized, if calling before ProcessData.registerAnnotatedDataTypes()

		public DataField(String fieldName, Class<E> dataType) {
			this.fieldName = fieldName;
			this.dataType = dataType;
			this.hash = 31 * dataType.getName().hashCode() + fieldName.hashCode();
		}

		public String getFieldName() {
			return fieldName;
		}

		public Class<E> getDataType() {
			return dataType;
		}

		public DataType getDataTypeProcess() {
			if (lazy_dataTypeProcess == null)
				lazy_dataTypeProcess = ProcessData.INSTANCE.getDataType(dataType);
			return lazy_dataTypeProcess;
		}

		//////////////////////////

		@Override
		public int hashCode() {
			return hash;
		}

		@Override
		public boolean equals(Object obj) {
			return this == obj || obj instanceof DataField<?> other && hash == other.hash && dataType == other.dataType && fieldName.equals(other.fieldName);
		}
	}

	/////////////////

	public static class DefaultKeys {
		public static final DataField<CompoundTag> COMPOUND = constructField("compound", CompoundTag.class);
		public static final DataField<Integer> MAX_TIME = constructField("max_time", Integer.class);
		public static final DataField<Integer> CASTER = constructField("caster", Integer.class);
		public static final DataField<Float> YAW = constructField("yaw", Float.class);
		public static final DataField<Float> PITCH = constructField("pitch", Float.class);
		public static final DataField<Vec3> LOOK = constructField("look", Vec3.class);
		public static final DataField<Vec3> ORIGIN = constructField("origin", Vec3.class);
		public static final DataField<Integer> ENTITY_HIT = constructField("entity_hit", Integer.class);
		public static final DataField<BlockPos> BLOCK_HIT = constructField("block_hit", BlockPos.class);
		public static final DataField<Direction> FACE_HIT = constructField("face_hit", Direction.class);
		public static final DataField<IManaCapability> CAPABILITY = constructField("capability", IManaCapability.class);
		public static final DataField<Vec3> TARGET_HIT = constructField("target_hit", Vec3.class);
		public static final DataField<BlockState> BLOCK_STATE = constructField("block_state", BlockState.class);
		public static final DataField<Long> SEED = constructField("seed", Long.class);
		public static final DataField<BlockSet> BLOCK_SET = constructField("block_set", BlockSet.class);
		public static final DataField<BlockStateCache> BLOCKSTATE_CACHE = constructField("blockstate_cache", BlockStateCache.class);
		public static final DataField<java.util.UUID> UUID = constructField("uuid", UUID.class);
		public static final DataField<String> CUSTOM_TAG = constructField("tag", String.class);
	}
}
