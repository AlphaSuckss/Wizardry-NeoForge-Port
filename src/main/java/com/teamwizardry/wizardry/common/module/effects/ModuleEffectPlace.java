package com.teamwizardry.wizardry.common.module.effects;

import com.teamwizardry.wizardry.api.spell.IBlockSelectable;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;
import java.util.Set;

import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.BLOCK_HIT;
import static com.teamwizardry.wizardry.api.spell.SpellData.DefaultKeys.FACE_HIT;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID="effect_place")
public class ModuleEffectPlace implements IModuleEffect, IBlockSelectable {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_aoe"};
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		BlockPos targetPos = spell.getData(BLOCK_HIT);
		Entity caster = spell.getCaster(world);
		Direction facing = spell.getData(FACE_HIT);

		if (facing == null || targetPos == null) return false;

		double area = spellRing.getAttributeValue(world, AttributeRegistry.AREA, spell);

		if (caster instanceof Player) {
			BlockState selected = instance.getSelectedBlockState((Player) caster);
			if (selected == null) return true;

			BlockState targetState = world.getBlockState(targetPos);
			List<ItemStack> stacks = instance.getAllOfStackFromInventory((Player) caster, selected);
			if (stacks.isEmpty()) return true;
			
			int stackCount = instance.getCountOfStacks(stacks);
			Set<BlockPos> blocks = BlockUtils.blocksInSquare(targetPos, facing, Math.min(stackCount, (int) area), Mth.ceil(Math.sqrt(area)) / 2, pos -> {
				BlockPos front = pos.relative(facing);
				if (!world.getBlockState(front).canBeReplaced()) return true;

				BlockState state = world.getBlockState(pos);
				return state.getBlock() != targetState.getBlock();
			});
			if (blocks.isEmpty()) {
				blocks.add(targetPos);
			}

			for (BlockPos pos : blocks) {
				BlockPos front = pos.relative(facing);
				if (!world.getBlockState(front).canBeReplaced() || !BlockUtils.mayEdit(world, front, caster)) continue;
				if (!spellRing.taxCaster(world, spell, 1 / area, false)) return false;

				ItemStack availableStack = instance.getAvailableStack(stacks);
				if (availableStack == null) return true;

				BlockUtils.placeStack(world, pos, facing, availableStack, caster);
			}

		} else {
			List<ItemEntity> items = world.getEntitiesOfClass(ItemEntity.class, new AABB(targetPos).inflate(3, 3, 3));
			for (ItemEntity item : items) {
				if (!(item.getItem().getItem() instanceof BlockItem)) continue;
				if (!spellRing.taxCaster(world, spell, true)) return false;

				// Clients only hear about a new stack.
				ItemStack stack = item.getItem().copy();
				if (BlockUtils.placeStack(world, targetPos, facing, stack, caster)) item.setItem(stack);
				break;
			}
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

		BlockPos targetPos = data.getData(SpellData.DefaultKeys.BLOCK_HIT);
		Direction facing = data.getFaceHit();
		Entity caster = data.getCaster(world);

		if (facing == null || targetPos == null) return data;

		double area = ring.getAttributeValue(world, AttributeRegistry.AREA, data);

		if (caster instanceof Player) {
			BlockState selected = instance.getSelectedBlockState((Player) caster);
			if (selected == null) return data;

			BlockState targetState = world.getBlockState(targetPos);
			List<ItemStack> stacks = instance.getAllOfStackFromInventory((Player) caster, selected);
			if (stacks.isEmpty()) return data;

			int stackCount = instance.getCountOfStacks(stacks);
			Set<BlockPos> blocks = BlockUtils.blocksInSquare(targetPos, facing, Math.min(stackCount, (int) area), (int) ((Math.sqrt(area)+1)/2), pos -> {
				if (BlockUtils.isAnyAir(targetState)) return true;

				BlockPos.MutableBlockPos mutable = pos.mutable();
				BlockState adjacentState = instance.getCachableBlockstate(world, mutable.relative(facing), data);
				if (!adjacentState.isAir()) return true;

				BlockState state = instance.getCachableBlockstate(world, pos, data);
				return state.getBlock() != targetState.getBlock();
			});

			if (blocks.isEmpty()) {
				if (targetState.isAir())
					RenderUtils.drawCubeOutline(world, targetPos, targetState);
				else RenderUtils.drawFaceOutline(targetPos, facing);
			} else
				for (BlockPos areaPos : blocks) {
					BlockPos pos = areaPos.relative(facing);

					BlockPos.MutableBlockPos mutable = pos.mutable();
					for (Direction facing1 : Direction.values()) {

						mutable.move(facing1);

						if (blocks.contains(mutable)) {

							RenderUtils.drawFaceOutline(mutable, facing1.getOpposite());
						}
						mutable.move(facing1.getOpposite());
					}
				}
		}
		return data;
	}
}
