package com.teamwizardry.wizardry.api.capability.world;

import net.minecraft.core.registries.BuiltInRegistries;
import com.teamwizardry.wizardry.api.SpellObjectManager;
import com.teamwizardry.wizardry.common.core.TimeLock;
import com.teamwizardry.wizardry.init.ModBlocks;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class StandardWizardryWorld implements WizardryWorld {
	private final Level world;
	private SpellObjectManager spellObjectManager = null;
	private final TimeLock timeLock = new TimeLock();
	private final Map<BlockPos, Map<BlockPos, BlockState>> phased = new HashMap<>();
	private final HashMap<UUID, Integer> zombieBackupTracker = new HashMap<>();

	public StandardWizardryWorld(Level world) {
		this.world = world;
		spellObjectManager = new SpellObjectManager(world);
	}

	@Override
	public SpellObjectManager getSpellObjectManager() {
		return spellObjectManager;
	}

	@Override
	public TimeLock getTimeLock() {
		return timeLock;
	}

	@Override
	public void phaseOut(BlockPos place, Map<BlockPos, BlockState> blocks) {
		Map<BlockPos, BlockState> here = phased.computeIfAbsent(place, p -> new HashMap<>());
		blocks.forEach(here::putIfAbsent);
	}

	@Override
	public void phaseIn(BlockPos place) {
		Map<BlockPos, BlockState> blocks = phased.remove(place);
		if (blocks == null) return;
		blocks.forEach((pos, state) -> {
			if (world.getBlockState(pos).is(ModBlocks.FAKE_AIR)) world.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		});
		blocks.keySet().forEach(pos -> world.updateNeighborsAt(pos, world.getBlockState(pos).getBlock()));
	}

	@Override
	public int getBackupCount(UUID player) {
		return zombieBackupTracker.getOrDefault(player, 0);
	}

	@Override
	public void incBackupCount(UUID player) {
		zombieBackupTracker.merge(player, 1, Integer::sum);
	}

	@Override
	public void decBackupCount(UUID player) {
		zombieBackupTracker.computeIfPresent(player, (id, count) -> count > 1 ? count - 1 : null);
	}

	@Override
	public CompoundTag serializeNBT() {
		CompoundTag compound = new CompoundTag();
		compound.put("spell_object_manager", spellObjectManager.manager.toNbt());
		ListTag places = new ListTag();
		phased.forEach((place, blocks) -> {
			CompoundTag entry = new CompoundTag();
			entry.putLong("pos", place.asLong());
			ListTag states = new ListTag();
			blocks.forEach((pos, state) -> {
				CompoundTag block = NbtUtils.writeBlockState(state);
				block.putLong("pos", pos.asLong());
				states.add(block);
			});
			entry.put("blocks", states);
			places.add(entry);
		});
		compound.put("phased", places);
		CompoundTag backup = new CompoundTag();
		zombieBackupTracker.forEach((id, count) -> backup.putInt(id.toString(), count));
		compound.put("zombie_backup", backup);
		return compound;
	}

	@Override
	public void deserializeNBT(CompoundTag compound) {
		if (compound.contains("spell_object_manager")) {
			spellObjectManager = new SpellObjectManager(world);
			spellObjectManager.manager.fromNbt(compound.getCompound("spell_object_manager"));
		}
		phased.clear();
		for (Tag base : compound.getList("phased", Tag.TAG_COMPOUND)) {
			CompoundTag entry = (CompoundTag) base;
			Map<BlockPos, BlockState> blocks = new HashMap<>();
			for (Tag block : entry.getList("blocks", Tag.TAG_COMPOUND))
				blocks.put(BlockPos.of(((CompoundTag) block).getLong("pos")), NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), (CompoundTag) block));
			phased.put(BlockPos.of(entry.getLong("pos")), blocks);
		}
		zombieBackupTracker.clear();
		CompoundTag backup = compound.getCompound("zombie_backup");
		for (String id : backup.getAllKeys()) zombieBackupTracker.put(UUID.fromString(id), backup.getInt(id));
	}
}
