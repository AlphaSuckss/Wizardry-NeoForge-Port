package com.teamwizardry.wizardry.common.module.effects;

import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerPlayer;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.util.BlockUtils;
import com.teamwizardry.wizardry.api.util.RenderUtils;
import com.teamwizardry.wizardry.client.fx.LibParticles;
import com.teamwizardry.wizardry.common.module.shapes.ModuleShapeZone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Set;

import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.BLOCK_HIT;
import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.FACE_HIT;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID = "effect_break")
public class ModuleEffectBreak implements IModuleEffect {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_aoe", "modifier_increase_potency"};
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {

		BlockPos targetPos = spell.getData(BLOCK_HIT);
		Direction facing = spell.getData(FACE_HIT);
		Entity targetEntity = spell.getVictim(world);
		Entity caster = spell.getCaster(world);

		double range = spellRing.getAttributeValue(world, AttributeRegistry.AREA, spell);
		double strength = spellRing.getAttributeValue(world, AttributeRegistry.POTENCY, spell);

		if (targetEntity instanceof LivingEntity) {
			if (!spellRing.taxCaster(world, spell, true)) return false;
			for (EquipmentSlot slot : EquipmentSlot.values())
				if (slot.isArmor()) ((LivingEntity) targetEntity).getItemBySlot(slot).hurtAndBreak((int) strength, (LivingEntity) targetEntity, slot);
		}

		if (targetPos == null || facing == null) return targetEntity instanceof LivingEntity;
		Set<BlockPos> blocks = BlockUtils.blocksInSquare(targetPos, facing, (int) range, (int) ((Math.sqrt(range) + 1) / 2), pos -> {
			if (world.isEmptyBlock(pos)) return true;
			if (!world.isEmptyBlock(pos.relative(facing))) return true;
			BlockState state = world.getBlockState(pos);
			float hardness = state.getDestroySpeed(world, pos);
			return hardness < 0 || hardness > strength;
		});
		for (BlockPos pos : blocks) {
			if (!BlockUtils.mayEdit(world, pos, caster)) continue;
			if (!spellRing.taxCaster(world, spell, 1 / range, false)) return false;
			BlockState state = world.getBlockState(pos);
			// Everyone else already hears about it.
			if (BlockUtils.breakBlock(world, pos, state, BlockUtils.makeBreaker(world, pos, caster)) && caster instanceof ServerPlayer player)
				player.connection.send(new ClientboundLevelEventPacket(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state), false));
		}

		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Vec3 position = spell.getTarget(world);

		if (position == null) return;

		LibParticles.EXPLODE(world, position, instance.getPrimaryColor(), instance.getSecondaryColor(), 0.2, 0.3, 20, 40, 10, true);
	}

	@Override
	public SpellData renderVisualization(Level world, ModuleInstanceEffect instance, SpellData data, SpellRing ring, float partialTicks) {
		if (ring.getParentRing() != null
				&& ring.getParentRing().getModule() != null
				&& ring.getParentRing().getModule().getModuleClass() instanceof ModuleShapeZone)
			return data;


		BlockPos targetPos = data.getData(BLOCK_HIT);
		Direction facing = data.getData(FACE_HIT);

		double range = ring.getAttributeValue(world, AttributeRegistry.AREA, data);
		double strength = ring.getAttributeValue(world, AttributeRegistry.POTENCY, data);

		if (targetPos == null || facing == null) return data;
		Set<BlockPos> blocks = BlockUtils.blocksInSquare(targetPos, facing, (int) range, (int) ((Math.sqrt(range) + 1) / 2), pos ->
		{
			BlockPos.MutableBlockPos mutable = pos.mutable();
			if (!world.isEmptyBlock(mutable.relative(facing))) return true;
			BlockState state = world.getBlockState(pos);
			if (BlockUtils.isAnyAir(state)) return true;

			float hardness = state.getDestroySpeed(world, pos);
			return hardness < 0 || hardness > strength;
		});
		if (blocks.isEmpty()) return data;
		for (BlockPos pos : blocks) {
			BlockState state = world.getBlockState(pos);
			BlockPos.MutableBlockPos mutable = pos.mutable();
			for (Direction face : Direction.values()) {
				mutable.move(face);
				BlockState adjStat = instance.getCachableBlockstate(world, mutable, data);
				if (adjStat.getBlock() != state.getBlock() || !blocks.contains(mutable)) {
					RenderUtils.drawFaceOutline(mutable, face.getOpposite());
				}
				mutable.move(face.getOpposite());
			}
		}
		return data;
	}
}
