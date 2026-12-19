package com.teamwizardry.wizardry.common.core;

import net.minecraft.world.entity.Entity;
import javax.annotation.Nullable;
import com.teamwizardry.wizardry.Wizardry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public final class DamageSourceMana {
	private static final ResourceKey<DamageType> MANA = ResourceKey.create(Registries.DAMAGE_TYPE, Wizardry.location("mana"));
	private static final ResourceKey<DamageType> CRASH = ResourceKey.create(Registries.DAMAGE_TYPE, Wizardry.location("crash"));

	/** Like vanilla magic, but armor helps. */
	private static final ResourceKey<DamageType> SPELL = ResourceKey.create(Registries.DAMAGE_TYPE, Wizardry.location("spell"));

	private DamageSourceMana() {
	}

	public static DamageSource of(Level world) {
		return world.damageSources().source(MANA);
	}

	public static DamageSource spell(Level world, @Nullable Entity caster) {
		return world.damageSources().source(SPELL, caster);
	}

	public static DamageSource crash(LivingEntity source) {
		return source.damageSources().source(CRASH, source);
	}
}
