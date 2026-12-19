package com.teamwizardry.wizardry.mixin;

import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.Unique;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.teamwizardry.wizardry.init.ModPotions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The slippery effect: less control, and ground smoother than ice. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Unique
	private boolean wizardry$isSlippery() {
		return ((LivingEntity) (Object) this).hasEffect(ModPotions.SLIPPERY);
	}

	@ModifyVariable(method = "travel", at = @At("HEAD"), argsOnly = true)
	private Vec3 wizardry$halveInput(Vec3 input) {
		return wizardry$isSlippery() ? input.scale(0.5) : input;
	}

	@ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getFriction(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)F"))
	private float wizardry$friction(float friction) {
		return wizardry$isSlippery() ? 1.04f : friction;
	}
}
