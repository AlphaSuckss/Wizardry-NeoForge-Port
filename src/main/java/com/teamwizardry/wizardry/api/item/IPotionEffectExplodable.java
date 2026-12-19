package com.teamwizardry.wizardry.api.item;

import com.teamwizardry.wizardry.client.fx.LibParticles;
import com.teamwizardry.wizardry.lib.features.utilities.client.ClientRunnable;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Created by Demoniaque on 6/30/2016.
 */
public interface IPotionEffectExplodable {

	List<Holder<MobEffect>> POTIONS = List.of(MobEffects.MOVEMENT_SPEED, MobEffects.DIG_SPEED, MobEffects.DAMAGE_BOOST, MobEffects.JUMP, MobEffects.DAMAGE_RESISTANCE, MobEffects.FIRE_RESISTANCE, MobEffects.HEALTH_BOOST);

	default void explode(Entity entityIn) {

		Random rand = new Random();
		int range = 5;
		List<LivingEntity> entities = entityIn.level().getEntitiesOfClass(LivingEntity.class, new AABB(entityIn.getX() - range, entityIn.getY() - range, entityIn.getZ() - range, entityIn.getX() + range, entityIn.getY() + range, entityIn.getZ() + range));
		for (LivingEntity e : entities)
			e.addEffect(new MobEffectInstance(POTIONS.get(rand.nextInt(POTIONS.size())), (rand.nextInt(30) + 1) * 20, rand.nextInt(2) + 1));

		ClientRunnable.run(() -> LibParticles.FIZZING_EXPLOSION(entityIn.level(), entityIn.position()));
	}
}
