package com.teamwizardry.wizardry.mixin;

import com.teamwizardry.wizardry.common.potion.PotionPhase;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
	/** Phasing players are not pushed out of blocks. */
	@Inject(method = "moveTowardsClosestSpace", at = @At("HEAD"), cancellable = true)
	private void wizardry$stayInBlocks(double x, double z, CallbackInfo ci) {
		if (PotionPhase.isPhasing((LocalPlayer) (Object) this)) ci.cancel();
	}
}
