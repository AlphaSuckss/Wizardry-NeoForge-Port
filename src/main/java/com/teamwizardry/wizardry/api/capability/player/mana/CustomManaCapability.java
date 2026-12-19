package com.teamwizardry.wizardry.api.capability.player.mana;

import com.teamwizardry.wizardry.common.network.capability.PacketUpdateManaCap;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;

public class CustomManaCapability implements IManaCapability {
	private double mana;
	private double maxMana;
	private double burnout;
	private double maxBurnout;
	@Nullable
	private EnumBloodType bloodType;

	/** The store of a new player: no mana, and fully burnt out. */
	public CustomManaCapability() {
		this(100, 100, 0, 100);
	}

	public CustomManaCapability(double maxMana, double maxBurnout) {
		this(maxMana, maxBurnout, 0, 100);
	}

	public CustomManaCapability(double maxMana, double maxBurnout, double mana, double burnout) {
		this.maxMana = maxMana;
		this.maxBurnout = maxBurnout;
		this.mana = mana;
		this.burnout = burnout;
	}

	@Override
	public double getMana() {
		return mana;
	}

	@Override
	public void setMana(double mana) {
		this.mana = Mth.clamp(mana, 0, maxMana);
	}

	@Override
	public double getMaxMana() {
		return maxMana;
	}

	@Override
	public void setMaxMana(double maxMana) {
		this.maxMana = maxMana;
	}

	@Override
	public double getBurnout() {
		return burnout;
	}

	@Override
	public void setBurnout(double burnout) {
		this.burnout = Mth.clamp(burnout, 0, maxBurnout);
	}

	@Override
	public double getMaxBurnout() {
		return maxBurnout;
	}

	@Override
	public void setMaxBurnout(double maxBurnout) {
		this.maxBurnout = maxBurnout;
	}

	@Nullable
	@Override
	public EnumBloodType getBloodType() {
		return bloodType;
	}

	@Override
	public void setBloodType(EnumBloodType bloodType) {
		this.bloodType = bloodType;
	}

	@Override
	public CompoundTag serializeNBT() {
		return ManaCapabilityStorage.write(this);
	}

	@Override
	public void deserializeNBT(CompoundTag compound) {
		ManaCapabilityStorage.read(this, compound);
	}

	private boolean unsent;
	private int sentAt = -100;

	/** Sends what dataChanged held back. */
	public void flush(Entity entity) {
		if (unsent) dataChanged(entity);
	}

	@Override
	public void dataChanged(Entity entity) {
		if (!(entity instanceof ServerPlayer player)) return;
		// Mana changes all the time. A few times a second is enough to see it, and the rest waits for flush.
		unsent = player.tickCount - sentAt < 4 && player.tickCount >= sentAt;
		if (unsent) return;
		sentAt = player.tickCount;
		PacketHandler.NETWORK.sendTo(new PacketUpdateManaCap(serializeNBT()), player);
	}
}
