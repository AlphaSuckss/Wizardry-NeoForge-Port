package com.teamwizardry.wizardry.api.capability.player.mana;

import com.teamwizardry.wizardry.init.ModDataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/** Reads and writes the mana component of a stack. */
public class ItemManaCapability implements IManaCapability {
	private final ItemStack stack;

	public ItemManaCapability(ItemStack stack) {
		this.stack = stack;
	}

	private ManaData data() {
		return stack.getOrDefault(ModDataComponents.MANA, ManaData.empty(0, 0));
	}

	private void set(ManaData data) {
		stack.set(ModDataComponents.MANA, data);
	}

	@Override
	public double getMana() {
		return data().mana();
	}

	@Override
	public void setMana(double mana) {
		ManaData data = data();
		set(new ManaData(Mth.clamp(mana, 0, data.maxMana()), data.maxMana(), data.burnout(), data.maxBurnout()));
	}

	@Override
	public double getMaxMana() {
		return data().maxMana();
	}

	@Override
	public void setMaxMana(double maxMana) {
		ManaData data = data();
		set(new ManaData(data.mana(), maxMana, data.burnout(), data.maxBurnout()));
	}

	@Override
	public double getBurnout() {
		return data().burnout();
	}

	@Override
	public void setBurnout(double burnout) {
		ManaData data = data();
		set(new ManaData(data.mana(), data.maxMana(), Mth.clamp(burnout, 0, data.maxBurnout()), data.maxBurnout()));
	}

	@Override
	public double getMaxBurnout() {
		return data().maxBurnout();
	}

	@Override
	public void setMaxBurnout(double maxBurnout) {
		ManaData data = data();
		set(new ManaData(data.mana(), data.maxMana(), data.burnout(), maxBurnout));
	}

	@Nullable
	@Override
	public EnumBloodType getBloodType() {
		return null;
	}

	@Override
	public void setBloodType(EnumBloodType bloodType) {
	}

	@Override
	public CompoundTag serializeNBT() {
		return ManaCapabilityStorage.write(this);
	}

	@Override
	public void deserializeNBT(CompoundTag compound) {
		ManaCapabilityStorage.read(this, compound);
	}

	/** The stack itself is synced by its container. */
	@Override
	public void dataChanged(Entity entity) {
	}
}
