package com.teamwizardry.wizardry.common.module.effects;

import com.teamwizardry.wizardry.api.util.PosUtils;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.particle.functions.InterpColorHSV;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.ILingeringModule;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;


import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.ENTITY_HIT;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID="effect_gravity_well")
public class ModuleEffectGravityWell implements IModuleEffect, ILingeringModule {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_aoe", "modifier_increase_potency", "modifier_extend_time"};
	}

	@Override
	public boolean runOnStart(Level world, SpellData spell, SpellRing spellRing) {
		return spellRing.taxCaster(world, spell, true);
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);

		if (position == null) return false;

		double area = spellRing.getAttributeValue(world, AttributeRegistry.AREA, spell);

		final double upperMag = spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell) / 50.0;
		for (Entity entity : world.getEntities(null, new AABB(BlockPos.containing(position)).inflate(area, area, area))) {
			if (entity == null) continue;
			double dist = entity.position().distanceTo(position);
			if (dist < 2) continue;
			if (dist > area) continue;

			final double scale = 1.5;
			double mag = upperMag * (scale * dist / (-scale * dist - 1) + 1);

			Vec3 dir = position.subtract(entity.position()).normalize().scale(mag);

			entity.setDeltaMovement(entity.getDeltaMovement().x + ((dir.x)), entity.getDeltaMovement().y, entity.getDeltaMovement().z);
			entity.setDeltaMovement(entity.getDeltaMovement().x, entity.getDeltaMovement().y + ((dir.y)), entity.getDeltaMovement().z);
			entity.setDeltaMovement(entity.getDeltaMovement().x, entity.getDeltaMovement().y, entity.getDeltaMovement().z + ((dir.z)));
			entity.fallDistance = 0;
			entity.hurtMarked = true;
			PosUtils.allowFloating(entity);

			spell.addData(ENTITY_HIT, entity.getId());
		}

		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);

		if (position == null) return;

		double potency = spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell);
		double maxPotency = spellRing.getModule() != null ? spellRing.getModule().getAttributeRanges().get(AttributeRegistry.POTENCY).max : 1;

		ParticleBuilder glitter = new ParticleBuilder(0);
		glitter.setColorFunction(new InterpColorHSV(instance.getPrimaryColor(), instance.getSecondaryColor()));
		ParticleSpawner.spawn(glitter, world, new StaticInterp<>(position), 10, 10, (aFloat, particleBuilder) -> {
			particleBuilder.setScale((float) RandUtil.nextDouble(0.3, 1));
			particleBuilder.setAlphaFunction(new InterpFloatInOut(0.3f, (float) RandUtil.nextDouble(0.6, 1)));
			particleBuilder.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
			particleBuilder.setLifetime(RandUtil.nextInt(20, 30));
			particleBuilder.setScaleFunction(new InterpScale(1, 0));

			double radius = 1;
			double theta = 2.0f * (float) Math.PI * RandUtil.nextFloat();
			double r = radius * RandUtil.nextFloat();
			double x = r * Mth.cos((float) theta);
			double z = r * Mth.sin((float) theta);
			particleBuilder.setPositionOffset(new Vec3(x, RandUtil.nextDouble(-radius, radius), z).normalize().scale(RandUtil.nextFloat((float) ((maxPotency - potency) / maxPotency / 10.0))));
			particleBuilder.addMotion(particleBuilder.getPositionOffset().scale(-1.0 / RandUtil.nextDouble(10, 30)));
		});
	}

	@Override
	public int getLingeringTime(Level world, SpellData spell, SpellRing spellRing) {
		return (int) (spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell) * 10);
	}
}
