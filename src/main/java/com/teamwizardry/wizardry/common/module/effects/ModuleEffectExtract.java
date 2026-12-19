package com.teamwizardry.wizardry.common.module.effects;

import com.teamwizardry.wizardry.api.util.BlockUtils;
import net.neoforged.neoforge.capabilities.Capabilities;
import com.teamwizardry.wizardry.api.item.BaublesSupport;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.client.fx.LibParticles;
import com.teamwizardry.wizardry.init.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID = "effect_extract")
public class ModuleEffectExtract implements IModuleEffect {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_potency", "modifier_extend_time"};
	}

	private static boolean shouldContinue(Entity caster, LivingEntity target, ItemStack stack) {
		if (!(caster instanceof LivingEntity)) return true;

		ItemStack held = ((LivingEntity) caster).getMainHandItem();

		return !target.getUUID().equals(caster.getUUID()) || !ItemStack.matches(held, stack);
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Entity caster = spell.getCaster(world);
		Entity targetEntity = spell.getVictim(world);
		BlockPos targetPos = spell.getTargetPos();
		Direction facing = spell.getFaceHit();

		if (caster == null) return true;

		double potency = spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell);
		double maxPotency = spellRing.getModule() != null ? spellRing.getModule().getAttributeRanges().get(AttributeRegistry.POTENCY).max : 0;
		float powerLevel = (float) (potency / maxPotency);
		double duration = spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell);

		if (targetEntity instanceof LivingEntity) {
			if (!spellRing.taxCaster(world, spell, true)) return false;

			ItemStack stack = ItemStack.EMPTY;

			boolean success = false;

			if (!(targetEntity instanceof Player)) {
				stack = ((LivingEntity) targetEntity).getMainHandItem();
				if (stack.isEmpty()) {
					stack = ((LivingEntity) targetEntity).getOffhandItem();
				}
			}
			if (!stack.isEmpty()) success = true;

			if (!success)
				if (powerLevel <= 0.25) {
					// back to front of inv
					if (targetEntity instanceof Player) {
						for (int i = ((Player) targetEntity).getInventory().getContainerSize() - 1; i > 0; i--) {
							ItemStack invStack = ((Player) targetEntity).getInventory().getItem(i);
							if (!invStack.isEmpty() && shouldContinue(caster, (LivingEntity) targetEntity, invStack)) {
								stack = invStack;
								success = true;
								break;
							}
						}
					}
				} else if (powerLevel <= 0.5) {
					// front to back of inv
					if (targetEntity instanceof Player) {
						for (int i = 0; i < ((Player) targetEntity).getInventory().getContainerSize(); i++) {
							ItemStack invStack = ((Player) targetEntity).getInventory().getItem(i);
							if (!invStack.isEmpty() && shouldContinue(caster, (LivingEntity) targetEntity, invStack)) {
								stack = invStack;
								success = true;
								break;
							}
						}
					}
				} else {
					//baubles
					if (powerLevel >= 0.75) {
						for (ItemStack bauble : BaublesSupport.getAllBaubles((LivingEntity) targetEntity)) {
							if (bauble.isEmpty()) continue;
							stack = bauble;
							success = true;
							break;
						}
					}

					// remove armor
					if (!success) {
						for (ItemStack armorStack : ((LivingEntity) targetEntity).getArmorSlots()) {
							if (!armorStack.isEmpty()) {

								stack = armorStack;
								success = true;
								break;
							}
						}
					}

					// front to back
					if (!success) {
						if (targetEntity instanceof Player) {
							for (int i = 0; i < ((Player) targetEntity).getInventory().getContainerSize(); i++) {
								ItemStack invStack = ((Player) targetEntity).getInventory().getItem(i);
								if (!invStack.isEmpty() && shouldContinue(caster, (LivingEntity) targetEntity, invStack)) {
									stack = invStack;
									success = true;
									break;
								}
							}
						}
					}
				}

			if (!success || stack.isEmpty())
				return true;

			ItemStack left = stack.split(Math.max((int) (stack.getMaxStackSize() * powerLevel), 1));

			ItemEntity entityitem = new ItemEntity(world, targetEntity.getX(), targetEntity.getY(), targetEntity.getZ(), left);
			entityitem.setPickUpDelay((int) (duration));
			world.addFreshEntity(entityitem);
			world.playSound(null, targetEntity.blockPosition(), ModSounds.ENCHANTED_WHASHOOSH, SoundSource.NEUTRAL, 1, RandUtil.nextFloat(0.5f, 1.5f));


			return true;

		} else if (targetPos != null) {
			BlockEntity tile = world.getBlockEntity(targetPos);
			if (tile != null) {
				if (!BlockUtils.mayUse(world, targetPos, facing == null ? Direction.UP : facing, caster)) return true;

				IItemHandler cap = world.getCapability(Capabilities.ItemHandler.BLOCK, targetPos, facing);
				if (cap != null) {

					for (int i = 0; i < cap.getSlots(); i++) {
						if (!cap.extractItem(i, (int) potency, true).isEmpty()) {
							if (!spellRing.taxCaster(world, spell, true)) return false;
							ItemStack extracted = cap.extractItem(i, (int) potency, false);

							Vec3 pos = new Vec3(targetPos.getX(), targetPos.getY(), targetPos.getZ()).add(0.5, 0.5, 0.5);
							if (facing != null)
								pos = pos.add(Vec3.atLowerCornerOf(facing.getNormal()).scale(0.5));
							else
								pos = pos.add(0, 1, 0);

							ItemEntity entityitem = new ItemEntity(world, pos.x, pos.y, pos.z, extracted);
							entityitem.setPickUpDelay((int) duration);
							world.addFreshEntity(entityitem);
							world.playSound(null, targetPos, ModSounds.ENCHANTED_WHASHOOSH, SoundSource.NEUTRAL, 1, RandUtil.nextFloat(0.5f, 1.5f));

							return true;
						}
					}
				}
			}
		}

		return false;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData
			spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);

		if (position == null) return;

		LibParticles.EFFECT_REGENERATE(world, position, instance.getPrimaryColor());
	}
}
