package com.teamwizardry.wizardry.common.module.effects;

import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.server.level.ServerLevel;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.IBlockSelectable;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleRegistry;
import com.teamwizardry.wizardry.api.util.BlockUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RenderUtils;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.math.interpolate.position.InterpHelix;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.particle.functions.InterpColorHSV;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID="effect_substitution")
public class ModuleEffectSubstitution implements IModuleEffect, IBlockSelectable {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_increase_aoe"};
	}

	private static void teleport(Entity entity, Vec3 pos, float yaw, float pitch) {
		entity.stopRiding();
		if (entity instanceof ServerPlayer player) {
			player.connection.teleport(pos.x, pos.y, pos.z, yaw, pitch);
			return;
		}
		entity.setYRot(yaw);
		entity.setXRot(pitch);
		entity.teleportTo(pos.x, pos.y, pos.z);
	}

	/**
	 * How many items a block is worth. A double slab needs two.
	 *
	 * @return 0 if it is worth more than its own item, such as grown wheat
	 */
	private static int getCost(Level world, BlockPos pos, BlockState state) {
		int count = 0;
		for (ItemStack drop : BlockUtils.silkTouchDrops((ServerLevel) world, pos, state)) {
			if (!drop.is(state.getBlock().asItem())) return 0;
			count += drop.getCount();
		}
		return Math.max(count, 1);
	}

	/** Half of a door or a bed cannot be exchanged. */
	private static boolean isHalf(BlockState state) {
		return state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || state.hasProperty(BlockStateProperties.BED_PART);
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Entity targetEntity = spell.getVictim(world);
		Entity caster = spell.getCaster(world);
		BlockPos targetBlock = spell.getTargetPos();
		Direction facing = spell.getFaceHit();

		if (caster == null) return false;

		if (targetEntity instanceof LivingEntity) {
			if (!spellRing.taxCaster(world, spell, true)) return false;

			Vec3 posTarget = new Vec3(targetEntity.getX(), targetEntity.getY(), targetEntity.getZ()),
					posCaster = new Vec3(caster.getX(), caster.getY(), caster.getZ());
			float yawTarget = targetEntity.getYRot(),
					pitchTarget = targetEntity.getXRot(),
					yawCaster = caster.getYRot(),
					pitchCaster = caster.getXRot();

			teleport(targetEntity, posCaster, yawCaster, pitchCaster);
			teleport(caster, posTarget, yawTarget, pitchTarget);
			world.playSound(null, caster.blockPosition(), ModSounds.TELEPORT, SoundSource.NEUTRAL, 1, RandUtil.nextFloat());
			world.playSound(null, targetEntity.blockPosition(), ModSounds.TELEPORT, SoundSource.NEUTRAL, 1, RandUtil.nextFloat());

			return true;

		} else if (targetBlock != null && caster instanceof Player) {
			if (facing == null) return false;
			ItemStack hand = ((Player) caster).getMainHandItem();
			if (hand.isEmpty()) return false;

			if (NBTHelper.hasNBTEntry(hand, "selected")) {

				CompoundTag compound = NBTHelper.getCompound(hand, "selected");
				if (compound == null) return false;

				BlockState state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), compound);
				if (state.hasProperty(BlockStateProperties.WATERLOGGED)) state = state.setValue(BlockStateProperties.WATERLOGGED, false);
				BlockState touchedBlock = world.getBlockState(targetBlock);
				if (state.isAir() || isHalf(state) || isHalf(touchedBlock)) return false;
				int cost = getCost(world, targetBlock, state);
				if (cost == 0) return false;

				boolean misMatch = false;
				for (Property property : touchedBlock.getProperties()) {
					if (state.getProperties().contains(property)) {
						if (state.getValue(property).equals(touchedBlock.getValue(property))) {

						} else {
							misMatch = true;
						}
					}
				}
				if (touchedBlock.getBlock() == state.getBlock() && !misMatch) return false;

				double area = spellRing.getAttributeValue(world, AttributeRegistry.AREA, spell);

				ItemStack stackBlock = null;
				for (ItemStack stack : ((Player) caster).getInventory().items) {
					if (stack.isEmpty()) continue;
					if (!(stack.getItem() instanceof BlockItem)) continue;
					Block block = ((BlockItem) stack.getItem()).getBlock();
					if (block != state.getBlock()) continue;

					stackBlock = stack;
					break;
				}

				if (stackBlock == null || stackBlock.getCount() < cost) return false;
				world.playSound(null, targetBlock, ModSounds.TELEPORT, SoundSource.NEUTRAL, 1, RandUtil.nextFloat());

				Set<BlockPos> blocks = BlockUtils.blocksInSquare(targetBlock, facing, Math.min(stackBlock.getCount() / cost, (int) area), (int) ((Math.sqrt(area)+1)/2), pos -> {
					if (world.isEmptyBlock(pos)) return true;
					if (!world.isEmptyBlock(pos.relative(facing))) return true;

					BlockState block = world.getBlockState(pos);
					return block.getBlock() != touchedBlock.getBlock();
				});

				if (blocks.isEmpty()) return true;

				for (BlockPos pos : blocks) {
					if (stackBlock.getCount() < cost) return true;
					if (!spellRing.taxCaster(world, spell, 1 / area, false)) return false;
					if (world.isEmptyBlock(pos)) continue;
					if (world.getBlockState(pos).getBlock() == state.getBlock()) continue;

					ServerPlayer player = (ServerPlayer) caster;
					List<ItemStack> drops = BlockUtils.silkTouchDrops((ServerLevel) world, pos, world.getBlockState(pos));
					if (!BlockUtils.placeBlock(world, pos, state, player) || player.getAbilities().instabuild) continue;
					stackBlock.shrink(cost);
					// Drops what does not fit.
					drops.forEach(player.getInventory()::placeItemBackInInventory);
				}
			}
			return true;
		}

		return false;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Entity caster = spell.getCaster(world);
		BlockPos targetBlock = spell.getTargetPos();
		Entity targetEntity = spell.getVictim(world);

		if (targetEntity != null && caster != null) {

			ParticleBuilder glitter = new ParticleBuilder(RandUtil.nextInt(20, 30));
			glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
			glitter.setColorFunction(new InterpColorHSV(instance.getPrimaryColor(), instance.getSecondaryColor()));
			ParticleSpawner.spawn(glitter, world, new StaticInterp<>(new Vec3(targetEntity.getX(), targetEntity.getY(), targetEntity.getZ())), 50, RandUtil.nextInt(20, 30), (aFloat, particleBuilder) -> {
				glitter.setScale((float) RandUtil.nextDouble(0.3, 1));
				glitter.setAlphaFunction(new InterpFloatInOut(0.3f, (float) RandUtil.nextDouble(0.6, 1)));
				glitter.setLifetime(RandUtil.nextInt(10, 20));
				glitter.setScaleFunction(new InterpScale(1, 0));
				glitter.setPositionFunction(new InterpHelix(
						new Vec3(0, 0, 0),
						new Vec3(0, 2, 0),
						0.5f, 0f, 1, RandUtil.nextFloat()
				));
			});

			glitter.setColorFunction(new InterpColorHSV(instance.getSecondaryColor(), instance.getPrimaryColor()));
			ParticleSpawner.spawn(glitter, world, new StaticInterp<>(new Vec3(caster.getX(), caster.getY(), caster.getZ())), 50, RandUtil.nextInt(20, 30), (aFloat, particleBuilder) -> {
				glitter.setScale((float) RandUtil.nextDouble(0.3, 1));
				glitter.setAlphaFunction(new InterpFloatInOut(0.3f, (float) RandUtil.nextDouble(0.6, 1)));
				glitter.setLifetime(RandUtil.nextInt(10, 20));
				glitter.setScaleFunction(new InterpScale(1, 0));
				glitter.setPositionFunction(new InterpHelix(
						new Vec3(0, 0, 0),
						new Vec3(0, 4, 0),
						1f, 0f, 1, RandUtil.nextFloat()
				));
			});
		} else if (targetBlock != null) {
			ParticleBuilder glitter = new ParticleBuilder(RandUtil.nextInt(20, 30));
			glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
			glitter.setColorFunction(new InterpColorHSV(instance.getPrimaryColor(), instance.getSecondaryColor()));
			ParticleSpawner.spawn(glitter, world, new StaticInterp<>(Vec3.atLowerCornerOf(targetBlock).add(0.5, 0.5, 0.5)), 20, 0, (aFloat, particleBuilder) -> {
				glitter.setScale((float) RandUtil.nextDouble(0.3, 1));
				glitter.setAlphaFunction(new InterpFloatInOut(0.3f, (float) RandUtil.nextDouble(0.6, 1)));
				glitter.setLifetime(RandUtil.nextInt(10, 20));
				glitter.setScaleFunction(new InterpScale(1, 0));
				glitter.setMotion(new Vec3(
						RandUtil.nextDouble(-0.1, 0.1),
						RandUtil.nextDouble(-0.1, 0.1),
						RandUtil.nextDouble(-0.1, 0.1)
				));
			});
		}
	}

	@Override
	public SpellData renderVisualization(Level world, ModuleInstanceEffect instance, SpellData data, SpellRing ring, float partialTicks) {
		if (ring.getParentRing() != null
				&& ring.getParentRing().getModule() != null
				&& ring.getParentRing().getModule() == ModuleRegistry.INSTANCE.getModule("event_collide_entity"))
			return data;

		Entity caster = data.getCaster(world);
		BlockPos targetBlock = data.getTargetPos();
		Direction facing = data.getFaceHit();


		if (!(caster instanceof LivingEntity)) return data;
		ItemStack hand = ((LivingEntity) caster).getMainHandItem();

		if (hand.isEmpty()) return data;

		if (targetBlock != null && caster instanceof Player) {
			if (facing == null) return data;
			if (NBTHelper.hasNBTEntry(hand, "selected")) {
				CompoundTag compound = NBTHelper.getCompound(hand, "selected");
				if (compound == null) return data;

				BlockState state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), compound);
				BlockState targetState = instance.getCachableBlockstate(world, targetBlock, data);
				if (targetState.getBlock() == state.getBlock()) return data;

				double area = ring.getAttributeValue(world, AttributeRegistry.AREA, data);

				ItemStack stackBlock = null;
				for (ItemStack stack : ((Player) caster).getInventory().items) {
					if (stack.isEmpty()) continue;
					if (!(stack.getItem() instanceof BlockItem)) continue;
					Block block = ((BlockItem) stack.getItem()).getBlock();
					if (block != state.getBlock()) continue;
					stackBlock = stack;
					break;
				}

				if (stackBlock == null) return data;
				stackBlock = stackBlock.copy();

				Set<BlockPos> blocks = BlockUtils.blocksInSquare(targetBlock, facing, Math.min(stackBlock.getCount(), (int) area), (int) ((Math.sqrt(area)+1)/2), pos -> {
					BlockPos.MutableBlockPos mutable = pos.mutable();
					BlockState adjacentState = world.getBlockState(mutable.relative(facing));
					if (!adjacentState.isAir()) return true;

					BlockState block = world.getBlockState(pos);
					return block.getBlock() != targetState.getBlock();
				});

				if (blocks.isEmpty()) return data;

				HashMap<BlockPos, BlockState> blockStateCache = new HashMap<>();
				for (BlockPos pos : blocks) {
					blockStateCache.put(pos, world.getBlockState(pos));
				}

				HashMap<BlockPos, BlockState> tmpCache = new HashMap<>(blockStateCache);


				for (Map.Entry<BlockPos, BlockState> entry : tmpCache.entrySet()) {

					if (BlockUtils.isAnyAir(entry.getValue())) continue;

					BlockPos.MutableBlockPos mutable = entry.getKey().mutable();
					for (Direction face : Direction.values()) {

						mutable.move(face);

						BlockState adjState;
						if (!blockStateCache.containsKey(mutable)) {
							adjState = world.getBlockState(mutable);
							blockStateCache.put(mutable.immutable(), adjState);
						} else adjState = blockStateCache.get(mutable);

						if (adjState.getBlock() != targetState.getBlock() || !blocks.contains(mutable)) {

							RenderUtils.drawFaceOutline(mutable, face.getOpposite());
						}
						mutable.move(face.getOpposite());
					}
				}
			}
		}

		return data;
	}
}
