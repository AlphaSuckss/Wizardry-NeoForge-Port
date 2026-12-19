package com.teamwizardry.wizardry.common.item.tools;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.init.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.common.property.Properties;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/** Strikes with magic instead of steel: a weak hit that ignores armor and hit protection. Knockback makes it stronger. */
@EventBusSubscriber(modid = Wizardry.MODID)
public class ItemUnicornDagger extends SwordItem {
	private static final Tier UNICORN_HORN = new SimpleTier(BlockTags.INCORRECT_FOR_WOODEN_TOOL, 250, 0, -3, 15, () -> Ingredient.of(ModItems.UNICORN_HORN));

	public ItemUnicornDagger() {
		super(UNICORN_HORN, new Properties().rarity(Rarity.UNCOMMON).attributes(SwordItem.createAttributes(UNICORN_HORN, 3, -2.4f)));
	}

	@SubscribeEvent
	public static void onAttackEntity(AttackEntityEvent event) {
		Player attacker = event.getEntity();
		ItemStack dagger = attacker.getMainHandItem();
		if (attacker.level().isClientSide || !dagger.is(ModItems.UNICORN_DAGGER) || !(event.getTarget() instanceof LivingEntity target) || !target.isAttackable() || target.invulnerableTime > 0) return;
		float charge = attacker.getAttackStrengthScale(0.5f);
		float damage = 1 + dagger.getEnchantmentLevel(attacker.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.KNOCKBACK));
		target.hurt(attacker.damageSources().indirectMagic(attacker, attacker), damage * (0.2f + charge * charge * 0.8f));
		target.invulnerableTime = 0;
	}
}
