package com.teamwizardry.wizardry.crafting.burnable;

import com.teamwizardry.wizardry.lib.features.network.PacketHandler;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.common.network.PacketDevilDustFizzle;
import com.teamwizardry.wizardry.init.ModSounds;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import com.teamwizardry.wizardry.lib.features.network.NetworkRegistry;

public class FireRecipe {
	protected int maxDuration;
	protected int currentDuration;

	protected ItemStack output;

	public FireRecipe(ItemStack output, int maxDuration) {
		this.output = output.copy();
		this.maxDuration = maxDuration;
		this.currentDuration = 0;
	}

	public void reset() {
		this.currentDuration = 0;
	}

	public void tick(Level world, BlockPos pos) {
		currentDuration++;
		if (currentDuration % 10 == 0) {
			PacketHandler.NETWORK.sendToAllAround(new PacketDevilDustFizzle(Vec3.atLowerCornerOf(pos).add(0.5, 0.5, 0.5), currentDuration), new NetworkRegistry.TargetPoint(world, pos.getX(), pos.getY(), pos.getZ(), 20));
			world.playSound(null, pos.getX(), pos.getY(), pos.getZ(), ModSounds.FRYING_SIZZLE, SoundSource.BLOCKS, 0.7F, (float) RandUtil.nextDouble(0.8, 1.3));
		}
	}

	public boolean isFinished() {
		return currentDuration >= maxDuration;
	}

	public ItemStack finish(ItemEntity entity) {
		int count = output.getCount();
		ItemStack input = entity.getItem();
		if (input.isEmpty()) {
			entity.discard();
			return ItemStack.EMPTY;
		}
		count *= input.getCount();
		ItemStack out = output.copy();
		out.setCount(count);
		return out;
	}

	public FireRecipe copy() {
		return new FireRecipe(output.copy(), maxDuration);
	}

	public ItemStack getOutput() {
		return output.copy();
	}
}
