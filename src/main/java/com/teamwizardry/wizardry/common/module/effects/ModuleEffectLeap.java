package com.teamwizardry.wizardry.common.module.effects;

import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import com.teamwizardry.wizardry.api.spell.IOverrideCooldown;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.client.fx.LibParticles;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.LOOK;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID="effect_leap")
public class ModuleEffectLeap implements IModuleEffect, IOverrideCooldown {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_potency"};
	}

	@Override
	public int getNewCooldown(Level world, SpellData spell, SpellRing ring) {
		Entity target = spell.getCaster(world);
		if (!(target instanceof LivingEntity))
			return 50;

		ItemStack stack = ((LivingEntity) target).getMainHandItem();

		if (stack.isEmpty()
				|| !NBTHelper.hasNBTEntry(stack, "jump_count")
				|| !NBTHelper.hasNBTEntry(stack, "max_jumps")
				|| !NBTHelper.hasNBTEntry(stack, "jump_timer"))
			return 50;

		int jumpCount = NBTHelper.getInt(stack, "jump_count", 0);
		int maxJumps = NBTHelper.getInt(stack, "max_jumps", 0);

		if (jumpCount <= 1) {

			NBTHelper.removeNBTEntry(stack, "jump_timer");
			NBTHelper.removeNBTEntry(stack, "jump_count");
			NBTHelper.removeNBTEntry(stack, "max_jumps");
			return 50;
		}

		NBTHelper.setInt(stack, "jump_count", jumpCount - 1);
		return (maxJumps + 5) - jumpCount;
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 lookVec = spell.getData(LOOK);
		Entity target = spell.getVictim(world);

		if (!(target instanceof LivingEntity)) return true;

		ItemStack stack = ((LivingEntity) target).getMainHandItem();
		if (stack.isEmpty()) return true;
		if (lookVec == null) return true;

		if (!target.isNoGravity()) {
			double potency = spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell);
			if (!spellRing.taxCaster(world, spell, true)) return false;

			if (target instanceof Player && (!NBTHelper.hasNBTEntry(stack, "jump_count")
					|| !NBTHelper.hasNBTEntry(stack, "max_jumps")
					|| !NBTHelper.hasNBTEntry(stack, "jump_timer"))) {
				NBTHelper.setInt(stack, "jump_count", (int) potency);
				NBTHelper.setInt(stack, "max_jumps", (int) potency);
				NBTHelper.setLong(stack, "jump_timer", world.getGameTime() + 200);
			}

			target.setDeltaMovement(target.getDeltaMovement().x + (lookVec.x), target.getDeltaMovement().y, target.getDeltaMovement().z);
			target.setDeltaMovement(target.getDeltaMovement().x, target.getDeltaMovement().y + (0.65), target.getDeltaMovement().z);
			target.setDeltaMovement(target.getDeltaMovement().x, target.getDeltaMovement().y, target.getDeltaMovement().z + (lookVec.z));

			target.hurtMarked = true;
			target.fallDistance /= (1 + Mth.ceil(spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell) / 8));

			world.playSound(null, target.blockPosition(), ModSounds.FLY, SoundSource.NEUTRAL, 1, 1);
		}
		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);
		Entity entityHit = spell.getVictim(world);

		if (position == null) return;
		if (entityHit == null) return;

		if (!entityHit.isNoGravity()) {
			Vec3 normal = new Vec3(entityHit.getDeltaMovement().x, entityHit.getDeltaMovement().y, entityHit.getDeltaMovement().z).normalize().scale(1 / 2.0);

			LibParticles.AIR_THROTTLE(world, position, normal, instance.getPrimaryColor(), instance.getSecondaryColor(), 0.5);

		}
	}

	@SubscribeEvent
	public void tickPlayer(PlayerTickEvent.Pre event) {
		Player player = event.getEntity();
		if (player.level().isClientSide) return;
		ItemStack stack = player.getMainHandItem();
		if (stack.isEmpty() || !NBTHelper.hasNBTEntry(stack, "jump_timer")) return;

		long left = NBTHelper.getLong(stack, "jump_timer", 0) - player.level().getGameTime();
		if (left > 0 && left <= 200 && !player.verticalCollision) return;
		NBTHelper.removeNBTEntry(stack, "jump_timer");
		NBTHelper.removeNBTEntry(stack, "jump_count");
		NBTHelper.removeNBTEntry(stack, "max_jumps");
	}
}
