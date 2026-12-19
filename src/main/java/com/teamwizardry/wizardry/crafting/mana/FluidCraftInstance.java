package com.teamwizardry.wizardry.crafting.mana;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

public abstract class FluidCraftInstance {
	protected final String name;
	protected final int maxDuration;
	protected final Fluid fluid;
	protected int currentDuration;

	protected FluidCraftInstance(String name, int maxDuration, Fluid fluid) {
		this.name = name;
		this.maxDuration = maxDuration;
		this.fluid = fluid;
	}

	public Fluid getFluid() {
		return fluid;
	}

	public abstract boolean isValid(Level world, BlockPos pos, List<ItemEntity> items);

	public void tick(Level world, BlockPos pos, List<ItemEntity> items) {
		currentDuration++;
	}

	public abstract void finish(Level world, BlockPos pos, List<ItemEntity> items);

	public boolean isFinished() {
		return currentDuration >= maxDuration;
	}

	public boolean isNamed(String name) {
		return this.name.equals(name);
	}

	public boolean isSame(FluidCraftInstance other) {
		return other.name.equals(name);
	}
}
