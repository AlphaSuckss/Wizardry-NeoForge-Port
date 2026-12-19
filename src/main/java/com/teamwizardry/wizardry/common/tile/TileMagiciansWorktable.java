package com.teamwizardry.wizardry.common.tile;

import com.teamwizardry.wizardry.api.spell.CommonWorktableModule;
import com.teamwizardry.wizardry.init.ModTiles;
import com.teamwizardry.wizardry.lib.features.base.block.tile.TileMod;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;

public class TileMagiciansWorktable extends TileMod {
	@Save
	public BlockPos linkedTable;
	@Save
	public ListTag commonModules;

	public TileMagiciansWorktable(BlockPos pos, BlockState state) {
		super(ModTiles.MAGICIANS_WORKTABLE, pos, state);
	}

	public void setCommonModules(Set<CommonWorktableModule> commonModules) {
		ListTag commonList = new ListTag();
		for (CommonWorktableModule commonModule : commonModules) commonList.add(commonModule.serializeNBT());
		setCommonModules(commonList);
	}

	public void setCommonModules(ListTag commonModules) {
		this.commonModules = commonModules;
		markDirty();
	}

	public Set<CommonWorktableModule> getCommonModules() {
		return new HashSet<>(CommonWorktableModule.readList(commonModules));
	}
}
