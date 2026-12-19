package com.teamwizardry.wizardry.common.module.effects;



import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Created by Demoniaque.
 */

@RegisterModule(ID="effect_leech")
public class ModuleEffectLeech implements IModuleEffect {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_potency"};
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Entity targetEntity = spell.getVictim(world);
		Entity caster = spell.getCaster(world);

		double potency = spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell);

		if (!spellRing.taxCaster(world, spell, true)) return false;

		if (targetEntity instanceof LivingEntity) {
			int invTime = targetEntity.invulnerableTime;
			targetEntity.invulnerableTime = 0;
			if (targetEntity instanceof Player) {

				double targetMana = ManaManager.getMana(targetEntity);

				targetEntity.hurt(world.damageSources().magic(), (float) potency);
				if (((LivingEntity) targetEntity).isDeadOrDying() && caster != null) {
					targetMana /= 2;
					targetMana = Math.min(targetMana, spellRing.getManaDrain(spell) * 2);
					ManaManager.forObject(caster).addMana(targetMana).close();
				}

			} else if (targetEntity instanceof Witch) {

				double targetMana = spellRing.getManaDrain(spell) * 2;

				targetEntity.hurt(world.damageSources().magic(), (float) potency);
				if (((LivingEntity) targetEntity).isDeadOrDying() && caster != null) {
					ManaManager.forObject(caster).addMana(targetMana).close();
				}

			} else {
				if (caster instanceof LivingEntity) ((LivingEntity) caster).setLastHurtMob(targetEntity);

				if (caster != null)
					targetEntity.hurt(world.damageSources().indirectMagic(caster, caster), (float) potency);
				else
					targetEntity.hurt(world.damageSources().magic(), (float) potency);

			}
			targetEntity.invulnerableTime = invTime;
		}

		Vec3 target = spell.getTargetWithFallback(world);
		if (target != null)
			world.playSound(null, BlockPos.containing(target), ModSounds.CHAINY_ZAP, SoundSource.NEUTRAL, 0.5f, 1f);
		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);

		if (position == null) return;

		ParticleBuilder glitter = new ParticleBuilder(10);
		glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		glitter.setCollision(true);
		glitter.setCanBounce(true);
		glitter.enableMotionCalculation();
		glitter.setAcceleration(new Vec3(0, RandUtil.nextDouble(-0.05, -0.035), 0));

		ParticleSpawner.spawn(glitter, world, new StaticInterp<>(position), 80, 0, (i, builder) -> {
			builder.setLifetime(RandUtil.nextInt(30, 60));
			builder.addMotion(new Vec3(RandUtil.nextDouble(-0.05, 0.05), RandUtil.nextDouble(0.01, 0.02), RandUtil.nextDouble(-0.05, 0.05)));
			builder.setScale((float) RandUtil.nextDouble(0.3, 0.5));
			builder.setAlphaFunction(new InterpFloatInOut(0.0f, 0.3f));
			builder.setColor(RandUtil.nextBoolean() ? spellRing.getPrimaryColor() : spellRing.getSecondaryColor());
		});
	}
}
