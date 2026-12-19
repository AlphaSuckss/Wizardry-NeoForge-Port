package com.teamwizardry.wizardry.api.capability.world;

import com.teamwizardry.wizardry.api.SpellObjectManager;
import com.teamwizardry.wizardry.common.core.TimeLock;
import com.teamwizardry.wizardry.lib.features.saving.NBTSerializable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public interface WizardryWorld extends NBTSerializable<CompoundTag> {
	SpellObjectManager getSpellObjectManager();

	/** The entities that a spell will send back in time. */
	TimeLock getTimeLock();

	/** Remembers blocks that a spell has phased out. The place is where the spell hit. */
	void phaseOut(BlockPos place, Map<BlockPos, BlockState> blocks);

	/** Puts the blocks back that were phased out at a place. */
	void phaseIn(BlockPos place);

	/** How many zombies a player has called up with the reinforcements spell. */
	int getBackupCount(UUID player);

	void incBackupCount(UUID player);

	void decBackupCount(UUID player);
}
