package com.teamwizardry.wizardry.api.spell;

import net.minecraft.core.registries.BuiltInRegistries;
import com.teamwizardry.wizardry.api.capability.player.mana.CustomManaCapability;
import com.teamwizardry.wizardry.api.capability.player.mana.IManaCapability;
import com.teamwizardry.wizardry.api.spell.ProcessData.Process;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterDataType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.*;

public class SpellDataTypes {

	private SpellDataTypes() {
	}

	@RegisterDataType(storageType = "net.minecraft.nbt.IntTag", dataType = "java.lang.Integer")
	public static class IntegerType implements Process<IntTag, Integer> {
		@Override
		public IntTag serialize(Integer object) {
			if (object == null) return IntTag.valueOf(1);
			return IntTag.valueOf(object);
		}

		@Override
		public Integer deserialize(IntTag object) {
			return object.getAsInt();
		}
	}

	@RegisterDataType(storageType = "net.minecraft.nbt.ListTag", dataType = "net.minecraft.nbt.ListTag")
	public static class NBTTagListType implements Process<ListTag, ListTag> {
		@Override
		public ListTag serialize(ListTag object) {
			return object == null ? new ListTag() : object;
		}

		@Override
		public ListTag deserialize(ListTag object) {
			return object;
		}
	}

	@RegisterDataType(storageType = "net.minecraft.nbt.CompoundTag", dataType = "net.minecraft.nbt.CompoundTag")
	public static class NBTTagCompoundType implements Process<CompoundTag, CompoundTag> {
		@Override
		public CompoundTag serialize(CompoundTag object) {
			return object == null ? new CompoundTag() : object;
		}

		@Override
		public CompoundTag deserialize(CompoundTag object) {
			return object;
		}
	}

	@RegisterDataType(storageType = "net.minecraft.nbt.FloatTag", dataType = "java.lang.Float")
	public static class FloatType implements Process<FloatTag, Float> {
		@Override
		public FloatTag serialize(Float object) {
			return FloatTag.valueOf(object);
		}

		@Override
		public Float deserialize(FloatTag object) {
			return object.getAsFloat();
		}
	}

	@RegisterDataType(storageType = "net.minecraft.nbt.CompoundTag", dataType = "net.minecraft.world.phys.Vec3")
	public static class Vec3dType implements Process<CompoundTag, Vec3> {
		@Override
		public CompoundTag serialize(Vec3 object) {
			CompoundTag compound = new CompoundTag();
			compound.putDouble("x", object.x);
			compound.putDouble("y", object.y);
			compound.putDouble("z", object.z);
			return compound;
		}

		@Override
		public Vec3 deserialize(CompoundTag object) {
			if (!object.contains("x", 6) || !object.contains("y", 6) || !object.contains("z", 6))
				return Vec3.ZERO;
			double x = object.getDouble("x");
			double y = object.getDouble("y");
			double z = object.getDouble("z");
			return new Vec3(x, y, z);
		}
	}

	@RegisterDataType(storageType = "net.minecraft.nbt.StringTag", dataType = "java.lang.String")
	public static class CustomTagType implements Process<StringTag, String> {

		@Override
		public StringTag serialize(String object) {
			return StringTag.valueOf(object);
		}

		@Nullable
		@Override
		public String deserialize(StringTag object) {
			return object.getAsString();
		}
	}

	@RegisterDataType(storageType = "net.minecraft.nbt.StringTag", dataType = "java.util.UUID")
	public static class UUIDType implements Process<StringTag, UUID> {
		@Override
		public StringTag serialize(UUID object) {
			return StringTag.valueOf(object.toString());
		}

		@Nullable
		@Override
		public UUID deserialize(StringTag object) {
			return UUID.fromString(object.getAsString());
		}
	}

	@RegisterDataType(storageType = "net.minecraft.nbt.LongTag", dataType = "net.minecraft.core.BlockPos")
	public static class BlockPosType implements Process<LongTag, BlockPos> {
		@Override
		public LongTag serialize(BlockPos object) {
			if (object == null) return LongTag.valueOf(-1L);
			return LongTag.valueOf(object.asLong());
		}

		@Override
		public BlockPos deserialize(LongTag object) {
			return BlockPos.of(object.getAsLong());
		}
	}

	@RegisterDataType(storageType = "net.minecraft.nbt.StringTag", dataType = "net.minecraft.core.Direction")
	public static class EnumFacingType implements Process<StringTag, Direction> {
		@Override
		public StringTag serialize(Direction object) {
			if (object == null) return StringTag.valueOf("UP");
			return StringTag.valueOf(object.name());
		}

		@Override
		public Direction deserialize(StringTag object) {
			return Direction.valueOf(object.getAsString());
		}
	}

	@RegisterDataType(storageType = "net.minecraft.nbt.CompoundTag", dataType = "com.teamwizardry.wizardry.api.capability.player.mana.IManaCapability")
	public static class ManaCapabilityType implements Process<CompoundTag, IManaCapability> {
		@Override
		public CompoundTag serialize(IManaCapability object) {
			if (object == null) return new CompoundTag();
			return object.serializeNBT();
		}

		@Override
		public IManaCapability deserialize(CompoundTag object) {
			CustomManaCapability cap = new CustomManaCapability();
			cap.deserializeNBT(object);
			return cap;
		}
	}

	@RegisterDataType(storageType = "net.minecraft.nbt.CompoundTag", dataType = "net.minecraft.world.level.block.state.BlockState")
	public static class BlockStateType implements Process<CompoundTag, BlockState> {
		@Override
		public CompoundTag serialize(BlockState object) {
			return object == null ? new CompoundTag() : NbtUtils.writeBlockState(object);
		}

		@Override
		public BlockState deserialize(CompoundTag object) {
			return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), object);
		}
	}

	@RegisterDataType(storageType = "net.minecraft.nbt.LongTag", dataType = "java.lang.Long")
	public static class LongType implements Process<LongTag, Long> {
		@Override
		public LongTag serialize(Long object) {
			if (object == null) return LongTag.valueOf(0);
			return LongTag.valueOf(object);
		}

		@Override
		public Long deserialize(LongTag object) {
			return object.getAsLong();
		}
	}

	@RegisterDataType(storageType = "net.minecraft.nbt.ListTag", dataType = "com.teamwizardry.wizardry.api.spell.SpellDataTypes$BlockSet")
	public static class BlockSetType implements Process<ListTag, BlockSet> {
		@Override
		public ListTag serialize(BlockSet object) {
			ListTag list = new ListTag();

			if (object == null) return list;

			for (BlockPos pos : object.getBlockSet()) {
				list.add(LongTag.valueOf(pos.asLong()));
			}

			return list;
		}

		@Override
		public BlockSet deserialize(ListTag object) {
			Set<BlockPos> poses = new HashSet<>();

			for (Tag base : object) {
				if (base instanceof LongTag) {
					poses.add(BlockPos.of(((LongTag) base).getAsLong()));
				}
			}

			return new BlockSet(poses);
		}
	}

	@RegisterDataType(storageType = "net.minecraft.nbt.ListTag", dataType = "com.teamwizardry.wizardry.api.spell.SpellDataTypes$BlockStateCache")
	public static class BlockStateCacheType implements Process<ListTag, BlockStateCache> {
		@Override
		public ListTag serialize(BlockStateCache object) {
			ListTag list = new ListTag();

			if (object == null) return list;

			for (Map.Entry<BlockPos, BlockState> entry : object.getBlockStateCache().entrySet()) {
				CompoundTag compound = new CompoundTag();
				compound.putLong("pos", entry.getKey().asLong());

				compound.put("blockstate", NbtUtils.writeBlockState(entry.getValue()));

				list.add(compound);
			}

			return list;
		}

		@Override
		public BlockStateCache deserialize(ListTag object) {
			HashMap<BlockPos, BlockState> stateCache = new HashMap<>();

			for (Tag base : object) {
				if (base instanceof CompoundTag) {

					CompoundTag compound = (CompoundTag) base;
					if (compound.contains("pos") && compound.contains("blockstate")) {
						BlockPos pos = BlockPos.of(compound.getLong("pos"));
						BlockState state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), compound.getCompound("blockstate"));

						stateCache.put(pos, state);

					}
				}
			}

			return new BlockStateCache(stateCache);
		}
	}

	////////////////

	public static class BlockSet {
		private final Set<BlockPos> blockSet;

		public BlockSet(Set<BlockPos> blockSet) {
			this.blockSet = blockSet;
		}

		public Set<BlockPos> getBlockSet() {
			return blockSet;
		}
	}

	public static class BlockStateCache {
		private final Map<BlockPos, BlockState> blockStateCache;

		public BlockStateCache(Map<BlockPos, BlockState> blockStateCache) {
			this.blockStateCache = blockStateCache;
		}

		public Map<BlockPos, BlockState> getBlockStateCache() {
			return blockStateCache;
		}
	}
}
