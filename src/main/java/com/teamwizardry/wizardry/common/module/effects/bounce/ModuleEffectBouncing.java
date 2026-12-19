package com.teamwizardry.wizardry.common.module.effects.bounce;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.ILingeringModule;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.util.BlockUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import com.teamwizardry.wizardry.init.ModPotions;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.particle.functions.InterpColorHSV;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@RegisterModule(ID = "effect_bouncing")
public class ModuleEffectBouncing implements IModuleEffect, ILingeringModule {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_extend_time"};
	}

	@Override
	public boolean runOnStart(Level world, SpellData spell, SpellRing spellRing) {
		Entity entity = spell.getVictim(world);

		BlockPos pos = spell.getTargetPos();
		if (pos == null) return true;

		double time = spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell) * 10;

		if (!spellRing.taxCaster(world, spell, true)) return false;

		if (entity instanceof LivingEntity) {
			BounceManager.INSTANCE.forEntity((LivingEntity) entity, (int) time);
		} else if (!BlockUtils.isAnyAir(world, pos)) {
			BounceManager.INSTANCE.forBlock(world, pos, (int) time);
			PacketHandler.NETWORK.sendToDimension(new PacketAddBouncyBlock(world, pos, (int) time), world);
		}

		world.playSound(null, pos, ModSounds.SLIME_SQUISHING, SoundSource.NEUTRAL, RandUtil.nextFloat(0.6f, 1f), RandUtil.nextFloat(0.5f, 1f));
		return true;
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {

		Entity target = spell.getVictim(world);

		if (ClientTickHandler.getTicks() % 10 == 0) return;
		if (target instanceof LivingEntity && ((LivingEntity) target).hasEffect(ModPotions.BOUNCING)) {

			ParticleBuilder glitter = new ParticleBuilder(30);
			glitter.setColorFunction(new InterpColorHSV(instance.getPrimaryColor(), instance.getSecondaryColor()));
			glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
			glitter.enableMotionCalculation();
			glitter.setCollision(true);

			ParticleSpawner.spawn(glitter, world, new StaticInterp<>(target.position().add(RandUtil.nextDouble(-0.5, 0.5), RandUtil.nextDouble(0, target.getBbHeight() / 3.0), RandUtil.nextDouble(-0.5, 0.5))), 1, 0, (aFloat, particleBuilder) -> {
				particleBuilder.setLifetime(RandUtil.nextInt(20, 25));
				particleBuilder.setScaleFunction(new InterpScale(RandUtil.nextFloat(1f, 1.5f), 0f));
				particleBuilder.setAlphaFunction(new InterpFloatInOut(0.3f, 0.3f));
				particleBuilder.setAcceleration(new Vec3(0, RandUtil.nextDouble(-0.005, -0.01), 0));
			});
		}
	}

	@Override
	public int getLingeringTime(Level world, SpellData spell, SpellRing spellRing) {
		double time = spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell) * 10;
		return (int) time;
	}
}
