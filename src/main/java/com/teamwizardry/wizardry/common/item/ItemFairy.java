package com.teamwizardry.wizardry.common.item;

import com.teamwizardry.wizardry.api.entity.fairy.FairyData;
import com.teamwizardry.wizardry.common.block.BlockJar;
import com.teamwizardry.wizardry.common.entity.EntityFairy;
import com.teamwizardry.wizardry.common.tile.TileJar;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.property.Properties;

public class ItemFairy extends ItemMod {
	public ItemFairy() {
		super("fairy_item", new Properties().stacksTo(1));
	}

	@Override
	public InteractionResult onItemUse(Player player, Level world, BlockPos pos, InteractionHand hand, Direction facing, float hitX, float hitY, float hitZ) {
		ItemStack stack = player.getItemInHand(hand);
		FairyData fairy = FairyData.deserialize(NBTHelper.getCompound(stack, "fairy"));
		if (fairy == null) return InteractionResult.PASS;
		if (world.isClientSide) return InteractionResult.SUCCESS;

		if (world.getBlockEntity(pos) instanceof TileJar jar) {
			if (jar.fairy != null) return InteractionResult.PASS;
			BlockJar.setFairy(world, pos, jar, fairy);
		} else {
			BlockPos target = pos.relative(facing);
			EntityFairy entity = new EntityFairy(world, fairy);
			entity.setPos(Vec3.atCenterOf(target));
			entity.originPos = target;
			world.addFreshEntity(entity);
		}
		stack.consume(1, player);
		world.playSound(null, pos, ModSounds.FAIRY, SoundSource.NEUTRAL, 1, 1);
		return InteractionResult.SUCCESS;
	}
}
