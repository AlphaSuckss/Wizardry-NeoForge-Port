package com.teamwizardry.wizardry.common.item.dusts;

import com.teamwizardry.wizardry.common.entity.EntityJumpPad;
import com.teamwizardry.wizardry.init.ModEntities;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.property.Properties;

public class ItemFairyDust extends ItemMod {
	public ItemFairyDust() {
		super("fairy_dust", new Properties());
	}

	@Override
	public InteractionResult onItemUse(Player player, Level world, BlockPos pos, InteractionHand hand, Direction facing, float hitX, float hitY, float hitZ) {
		if (world.isClientSide) return InteractionResult.SUCCESS;
		EntityJumpPad pad = new EntityJumpPad(ModEntities.JUMP_PAD, world);
		pad.setPos(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
		world.addFreshEntity(pad);
		player.getItemInHand(hand).consume(1, player);
		return InteractionResult.SUCCESS;
	}
}
