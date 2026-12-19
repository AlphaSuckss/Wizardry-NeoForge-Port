package com.teamwizardry.wizardry.common.module.effects;

import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.init.ModPotions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import com.teamwizardry.wizardry.Wizardry;

@RegisterModule(ID="effect_suffocate")
public class ModuleEffectSuffocate implements IModuleEffect {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_extend_time"};
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Entity entity = spell.getVictim(world);

		double time = spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell) * 10;

		if (!spellRing.taxCaster(world, spell, true)) return false;

		if (entity instanceof LivingEntity)
			((LivingEntity) entity).addEffect(new MobEffectInstance(ModPotions.SUFFOCATE, (int) time));

		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		// TODO: EffectSuffocate Particles
//		;
//		Vec3 position = spell.getTarget();
//
//		if (position == null) return;
//
//		ParticleBuilder glitter = new ParticleBuilder(1);
//		glitter.setAlphaFunction(new InterpFloatInOut(0.0f, 0.1f));
//		glitter.setRender(Wizardry.location(Constants.MISC.SPARKLE_BLURRED));
//		glitter.enableMotionCalculation();
//		glitter.setScaleFunction(new InterpScale(1, 0));
//		glitter.setAcceleration(new Vec3(0, -0.02, 0));
//		glitter.setCollision(true);
//		glitter.setCanBounce(true);
//		ParticleSpawner.spawn(glitter, world, new StaticInterp<>(position), RandUtil.nextInt(5, 15), 0, (aFloat, particleBuilder) -> {
//			double radius = 2;
//			double theta = 2.0f * (float) Math.PI * RandUtil.nextFloat();
//			double r = radius * RandUtil.nextFloat();
//			double x = r * Mth.cos((float) theta);
//			double z = r * Mth.sin((float) theta);
//			glitter.setScale(RandUtil.nextFloat());
//			glitter.setPositionOffset(new Vec3(x, RandUtil.nextDouble(-2, 2), z));
//			glitter.setLifetime(RandUtil.nextInt(50, 100));
//			Vec3 direction = position.add(glitter.getPositionOffset()).subtract(position).normalize().scale(1 / 5);
//			glitter.addMotion(direction.scale(RandUtil.nextDouble(0.5, 1)));
//		});

	}
}
