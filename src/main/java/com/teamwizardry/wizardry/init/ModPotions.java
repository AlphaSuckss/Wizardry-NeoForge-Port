package com.teamwizardry.wizardry.init;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.spell.attribute.Operation;
import com.teamwizardry.wizardry.common.potion.PotionBase;
import com.teamwizardry.wizardry.common.potion.PotionCrash;
import com.teamwizardry.wizardry.common.potion.PotionGrace;
import com.teamwizardry.wizardry.common.potion.PotionLowGrav;
import com.teamwizardry.wizardry.common.potion.PotionPhase;
import com.teamwizardry.wizardry.common.potion.PotionSteroid;
import com.teamwizardry.wizardry.common.potion.PotionSuffocate;
import com.teamwizardry.wizardry.common.potion.PotionTimeLock;
import com.teamwizardry.wizardry.common.potion.PotionTimeSlow;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModPotions {
	public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Wizardry.MODID);

	public static final Holder<MobEffect> NULLIFY_GRAVITY = EFFECTS.register("nullify_gravity", () -> new PotionBase(MobEffectCategory.BENEFICIAL, 0x38AA9F)
			.addAttributeModifier(Attributes.GRAVITY, Wizardry.location("effect.nullify_gravity"), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, level -> -1));
	public static final Holder<MobEffect> STEROID = EFFECTS.register("steroid", PotionSteroid::new);
	public static final Holder<MobEffect> PHASE = EFFECTS.register("phase", PotionPhase::new);
	public static final Holder<MobEffect> TIME_SLOW = EFFECTS.register("time_slow", PotionTimeSlow::new);
	public static final Holder<MobEffect> TIME_LOCK = EFFECTS.register("time_lock", PotionTimeLock::new);
	public static final Holder<MobEffect> NULL_MOVEMENT = EFFECTS.register("null_movement", () -> new PotionBase(MobEffectCategory.HARMFUL, 0x111111));
	public static final Holder<MobEffect> SLIPPERY = EFFECTS.register("slippery", () -> new PotionBase(MobEffectCategory.BENEFICIAL, 0xABFCF0));
	public static final Holder<MobEffect> LOW_GRAVITY = EFFECTS.register("low_gravity", PotionLowGrav::new);
	public static final Holder<MobEffect> CRASH = EFFECTS.register("crash", PotionCrash::new);
	public static final Holder<MobEffect> SUFFOCATE = EFFECTS.register("suffocate", PotionSuffocate::new);
	public static final Holder<MobEffect> BOUNCING = EFFECTS.register("bouncing", () -> new PotionBase(MobEffectCategory.BENEFICIAL, 0xABFCF0));
	public static final Holder<MobEffect> GRACE = EFFECTS.register("grace", PotionGrace::new);

	private ModPotions() {
	}
}
