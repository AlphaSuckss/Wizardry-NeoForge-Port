package com.teamwizardry.wizardry.lib.features.tesr;

import net.minecraft.world.phys.AABB;
import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Draws one block entity. The matrix is already moved to the block's corner; see {@link TileRenderer}. */
public abstract class TileRenderHandler<T extends BlockEntity> {
	public final T tile;

	protected TileRenderHandler(T tile) {
		this.tile = tile;
	}

	private int lastTick = -1;

	/** Whether this is the first time in this tick. Only to be asked once per frame. */
	protected final boolean isNewTick() {
		int tick = ClientTickHandler.getTicks();
		if (tick == lastTick) return false;
		lastTick = tick;
		return true;
	}

	/** What it draws in. Outside the view it is not drawn. */
	public AABB getBounds() {
		return new AABB(tile.getBlockPos()).inflate(1);
	}

	public abstract void render(float partialTicks, int destroyStage, float alpha);
}
