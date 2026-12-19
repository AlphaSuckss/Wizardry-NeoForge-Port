package com.teamwizardry.wizardry.common.module.effects;

import com.teamwizardry.wizardry.api.capability.world.WizardryWorldCapability;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.client.fx.LibParticles;
import com.teamwizardry.wizardry.common.core.TimeLock;
import com.teamwizardry.wizardry.init.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Sends an entity back to where and how it was when the spell hit, once the time is up. */
@RegisterModule(ID = "effect_time_lock")
public class ModuleEffectTimeLock implements IModuleEffect {
	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_extend_time"};
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		if (world.isClientSide || !(spell.getVictim(world) instanceof LivingEntity target) || spell.getCaster(world) == null) return true;
		TimeLock locks = WizardryWorldCapability.get(world).getTimeLock();
		if (locks.isLocked(target)) return true;

		double time = spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell) * 10;
		if (!spellRing.taxCaster(world, spell, true)) return false;
		locks.start(target, Math.max(1, (int) time));
		world.playSound(null, target.blockPosition(), ModSounds.SOUND_BOMB, SoundSource.NEUTRAL, RandUtil.nextFloat(0.35f, 0.75f), RandUtil.nextFloat(0.35f, 1.5f));
		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);
		if (position != null) LibParticles.EFFECT_BURN(world, position, RandUtil.nextBoolean() ? instance.getSecondaryColor() : instance.getPrimaryColor());
	}
}
