package com.teamwizardry.wizardry.api.block;

import com.teamwizardry.wizardry.api.ConfigValues;
import com.teamwizardry.wizardry.lib.features.base.block.tile.TileMod;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Comparator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** A block entity that knows the others within reach, so that mana nodes do not have to search the world. */
public abstract class TileCachable extends TileMod {
	private static final Map<Level, Set<TileCachable>> LOADED = new WeakHashMap<>();

	/** The nearest first. Those that are gone remove themselves. */
	private final List<TileCachable> near = new ArrayList<>();

	protected TileCachable(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void onLoad() {
		super.onLoad();
		synchronized (LOADED) {
			Set<TileCachable> loaded = LOADED.computeIfAbsent(level, w -> Collections.newSetFromMap(new WeakHashMap<>()));
			double range = ConfigValues.networkLinkDistance * ConfigValues.networkLinkDistance;
			for (TileCachable tile : loaded) {
				if (tile == this || tile.isRemoved() || tile.getPos().distSqr(worldPosition) > range) continue;
				tile.addNear(this);
				addNear(tile);
			}
			loaded.add(this);
		}
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		synchronized (LOADED) {
			Set<TileCachable> loaded = LOADED.get(level);
			if (loaded != null) loaded.remove(this);
			for (TileCachable tile : near) tile.near.remove(this);
			near.clear();
		}
	}

	private void addNear(TileCachable tile) {
		if (near.contains(tile)) return;
		near.add(tile);
		near.sort(Comparator.comparingDouble(other -> other.getPos().distSqr(worldPosition)));
	}

	/** The other mana nodes within reach, the nearest first. Not to be changed. */
	List<TileCachable> getNear() {
		return near;
	}
}
