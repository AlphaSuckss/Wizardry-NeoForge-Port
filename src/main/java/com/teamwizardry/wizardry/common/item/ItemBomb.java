package com.teamwizardry.wizardry.common.item;

import com.teamwizardry.wizardry.common.entity.EntityBomb;
import com.teamwizardry.wizardry.lib.features.base.item.ItemMod;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.property.Properties;

public class ItemBomb extends ItemMod {
	public ItemBomb() {
		super("bomb", new Properties().stacksTo(1), "vortex_bomb", "repulsion_bomb");
	}

	@Override
	public InteractionResultHolder<ItemStack> onItemRightClick(Level world, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!world.isClientSide) {
			EntityBomb bomb = new EntityBomb(world, player);
			bomb.setBombItem(stack.copyWithCount(1));
			bomb.setPos(player.getX(), player.getEyeY(), player.getZ());
			bomb.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.5f, 1);
			world.addFreshEntity(bomb);
			stack.consume(1, player);
		}
		player.getCooldowns().addCooldown(this, 20);
		return InteractionResultHolder.sidedSuccess(stack, world.isClientSide);
	}
}
