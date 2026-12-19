package com.teamwizardry.wizardry.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.teamwizardry.wizardry.common.potion.PotionTimeSlow;
import com.teamwizardry.wizardry.common.potion.PotionPhase;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
	/** Time Slow. This runs for everything that moves, so it only does something for those who have the effect. */
	@WrapMethod(method = "move")
	private void wizardry$move(MoverType type, Vec3 motion, Operation<Void> original) {
		float scale = PotionTimeSlow.timeScale((Entity) (Object) this);
		original.call(type, scale < 0 ? motion : motion.scale(scale));
	}

	@Inject(method = "isInWall", at = @At("HEAD"), cancellable = true)
	private void wizardry$noSuffocation(CallbackInfoReturnable<Boolean> cir) {
		if (PotionPhase.isPhasing((Entity) (Object) this)) cir.setReturnValue(false);
	}
}
