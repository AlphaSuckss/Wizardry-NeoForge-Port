package com.teamwizardry.wizardry.common.module.effects.phase;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.capability.world.WizardryWorldCapability;
import com.teamwizardry.wizardry.api.spell.IDelayedModule;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellDataTypes.BlockSet;
import com.teamwizardry.wizardry.api.spell.SpellDataTypes.BlockStateCache;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import com.teamwizardry.wizardry.api.spell.annotation.RegisterModule;
import com.teamwizardry.wizardry.api.spell.attribute.AttributeRegistry;
import com.teamwizardry.wizardry.api.spell.module.IModuleEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstanceEffect;
import com.teamwizardry.wizardry.api.spell.module.ModuleRegistry;
import com.teamwizardry.wizardry.api.util.BlockUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RenderUtils;
import com.teamwizardry.wizardry.init.ModBlocks;
import com.teamwizardry.wizardry.init.ModPotions;
import com.teamwizardry.wizardry.init.ModSounds;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.*;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static com.teamwizardry.wizardry.api.util.PosUtils.getPerpendicularFacings;

/**
 * Created by Demoniaque.
 */
@RegisterModule(ID="effect_phase")
public class ModuleEffectPhase implements IModuleEffect, IDelayedModule {

	@Override
	public String[] compatibleModifiers() {
		return new String[]{"modifier_extend_time", "modifier_increase_aoe", "modifier_extend_range"};
	}

	/** The neighbours must not notice, or torches would fall off and water would flow in. */
	private static final int PHASED = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	@Override
	public void runDelayedEffect(Level world, SpellData spell, SpellRing spellRing) {
		BlockPos targetPos = spell.getTargetPos();
		if (targetPos == null) return;

		WizardryWorldCapability.get(world).phaseIn(targetPos);
	}

	@Override
	public boolean run(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Entity caster = spell.getCaster(world);
		Entity targetEntity = spell.getVictim(world);
		BlockPos targetPos = spell.getTargetPos();
		Direction faceHit = spell.getFaceHit();

		double duration = spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell) * 20;
		double area = Math.floor(spellRing.getAttributeValue(world, AttributeRegistry.AREA, spell));
		double range = spellRing.getAttributeValue(world, AttributeRegistry.RANGE, spell);

		if (!spellRing.taxCaster(world, spell, true)) return false;

		if (targetEntity instanceof LivingEntity) {
			LivingEntity entity = (LivingEntity) targetEntity;
			entity.addEffect(new MobEffectInstance(ModPotions.PHASE, (int) duration, 0, true, false));
			world.playSound(null, targetEntity.blockPosition(), ModSounds.ETHEREAL, SoundSource.NEUTRAL, 1, 1);
		}

		if (targetPos != null && faceHit != null) {
			world.playSound(null, targetPos, ModSounds.ETHEREAL, SoundSource.NEUTRAL, 1, 1);
			Map<BlockPos, BlockState> phased = new HashMap<>();
			ServerPlayer player = BlockUtils.makePlacer(world, targetPos, caster);
			BlockPos.MutableBlockPos mutable = targetPos.mutable();

			faceHit = faceHit.getOpposite();

			BlockState targetState = world.getBlockState(mutable);
			if (BlockUtils.isAnyAir(targetState)) return true;

			Set<BlockPos> poses = new HashSet<>();
			HashMap<BlockPos, BlockState> stateCache = new HashMap<>();

			int rangeTick = 0;
			while (rangeTick <= (int) range) {

				AABB bb = new AABB(Vec3.atLowerCornerOf(mutable), Vec3.atLowerCornerOf(mutable));
				switch (faceHit) {
					case DOWN:
					case UP:
						bb = bb.inflate(area + 1, 0, area + 1);
						break;
					case NORTH:
					case SOUTH:
						bb = bb.inflate(area + 1, area + 1, 0);
						break;
					case WEST:
					case EAST:
						bb = bb.inflate(0, area + 1, area + 1);
						break;
				}

				Set<BlockPos> edges = new HashSet<>();
				switch (faceHit) {
					case DOWN:
					case UP:
						for (int x = (int) bb.minX; x <= (int) bb.maxX; x++) {
							for (int z = (int) bb.minZ; z <= (int) bb.maxZ; z++) {
								if (x == (int) bb.maxX || x == (int) bb.minX) {
									edges.add(new BlockPos(x, mutable.getY(), z));
								} else if (z == (int) bb.minZ || z == (int) bb.maxZ) {
									edges.add(new BlockPos(x, mutable.getY(), z));
								}
							}
						}
						break;
					case NORTH:
					case SOUTH:
						for (int x = (int) bb.minX; x <= (int) bb.maxX; x++) {
							for (int y = (int) bb.minY; y <= (int) bb.maxY; y++) {
								if (y == (int) bb.maxY || y == (int) bb.minY) {
									edges.add(new BlockPos(x, y, mutable.getZ()));
								} else if (x == (int) bb.minX || x == (int) bb.maxX) {
									edges.add(new BlockPos(x, y, mutable.getZ()));
								}
							}
						}
						break;
					case WEST:
					case EAST:
						for (int z = (int) bb.minZ; z <= (int) bb.maxZ; z++) {
							for (int y = (int) bb.minY; y <= (int) bb.maxY; y++) {
								if (y == (int) bb.maxY || y == (int) bb.minY) {
									edges.add(new BlockPos(mutable.getX(), y, z));
								} else if (z == (int) bb.minZ || z == (int) bb.maxZ) {
									edges.add(new BlockPos(mutable.getX(), y, z));
								}
							}
						}
						break;
				}

				HashMap<BlockPos, BlockState> tmp = new HashMap<>();
				boolean fullAirPlane = true;
				int edgeAirCount = 0;
				int edgeBlockCount = 0;
				for (BlockPos pos : BlockPos.betweenClosed((int) bb.minX, (int) bb.minY, (int) bb.minZ, (int) bb.maxX, (int) bb.maxY, (int) bb.maxZ)) {
					pos = pos.immutable();

					BlockState originalState = world.getBlockState(pos);
					Block block = originalState.getBlock();

					if (edges.contains(pos)) {
						stateCache.put(pos, originalState);
						if (originalState.isAir()) edgeAirCount++;
						else edgeBlockCount++;
						continue;
					}

					if (block != Blocks.AIR && block != Blocks.CAVE_AIR && block != Blocks.VOID_AIR) fullAirPlane = false;
					if (block == ModBlocks.FAKE_AIR) continue;
					if (world.getBlockEntity(pos) != null) continue;

					tmp.put(pos, originalState);
				}

				if (!fullAirPlane) {
					if (edgeAirCount <= edgeBlockCount) {
						for (Map.Entry<BlockPos, BlockState> entry : tmp.entrySet()) {
							if (entry.getValue().isAir() || BlockUtils.isBlockBlacklistedInPhaseEffect(entry.getValue().getBlock())) {
								stateCache.put(entry.getKey(), entry.getValue());
								continue;
							}


							BlockState state = ModBlocks.FAKE_AIR.defaultBlockState();
							if (!BlockUtils.placeBlock(world, entry.getKey(), state, player, PHASED)) continue;
							phased.put(entry.getKey(), entry.getValue());

							stateCache.put(entry.getKey(), state);

						}
						poses.addAll(tmp.keySet());
					} else {
						for (Map.Entry<BlockPos, BlockState> entry : tmp.entrySet()) {
							if (entry.getValue().isAir() || BlockUtils.isBlockBlacklistedInPhaseEffect(entry.getValue().getBlock())) {
								stateCache.put(entry.getKey(), entry.getValue());
								continue;
							}


							BlockState state = ModBlocks.FAKE_AIR.defaultBlockState();
							if (!BlockUtils.placeBlock(world, entry.getKey(), state, player, PHASED)) continue;
							phased.put(entry.getKey(), entry.getValue());

							stateCache.put(entry.getKey(), state);

							poses.add(entry.getKey());
						}
					}
				} else break;

				mutable.move(faceHit);
				rangeTick++;
			}

			WizardryWorldCapability.get(world).phaseOut(targetPos, phased);

			//spell.addData(SpellData.DefaultKeys.NEMEZ, nemezDrive.serializeNBT());
			spell.addData(SpellData.DefaultKeys.BLOCK_SET, new BlockSet(poses));
			spell.addData(SpellData.DefaultKeys.BLOCKSTATE_CACHE, new BlockStateCache(stateCache));

			addDelayedSpell(world, spellRing, spell, (int) duration);
		}

		return true;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void renderSpell(Level world, ModuleInstanceEffect instance, SpellData spell, SpellRing spellRing) {
		Direction faceHit = spell.getFaceHit();

		Set<BlockPos> blockSet = spell.getDataWithFallback(SpellData.DefaultKeys.BLOCK_SET, new BlockSet(new HashSet<>())).getBlockSet();
		Map<BlockPos, BlockState> blockStateCache = spell.getDataWithFallback(SpellData.DefaultKeys.BLOCKSTATE_CACHE, new BlockStateCache(new HashMap<>())).getBlockStateCache();
		HashMap<BlockPos, BlockState> tmpCache = new HashMap<>(blockStateCache);

		double duration = spellRing.getAttributeValue(world, AttributeRegistry.DURATION, spell) * 20;
		PhasedBlockRenderer.addPhase(world, blockSet, (int) duration);

		if (faceHit != null) {
			for (Map.Entry<BlockPos, BlockState> entry : tmpCache.entrySet()) {

				BlockState thisState = entry.getValue();
				if (thisState.getBlock() != ModBlocks.FAKE_AIR) continue;

				ParticleBuilder glitter2 = new ParticleBuilder(10);
				glitter2.setRenderNormalLayer(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
				glitter2.disableRandom();
				ParticleSpawner.spawn(glitter2, world, new StaticInterp<>(Vec3.atLowerCornerOf(entry.getKey()).add(0.5, 0.5, 0.5)), 5, (int) duration, (aFloat, build) -> {
					build.setColor(Color.CYAN);
					//build.setAlphaFunction(new InterpFloatInOut(1f, 0.1f));
					build.setAlpha(RandUtil.nextFloat(0.05f, 0.2f));

					build.setPositionOffset(new Vec3(
							RandUtil.nextDouble(-0.5, 0.5),
							RandUtil.nextDouble(-0.5, 0.5),
							RandUtil.nextDouble(-0.5, 0.5)
					));
					build.setMotion(new Vec3(
							RandUtil.nextDouble(-0.001, 0.001),
							RandUtil.nextDouble(-0.001, 0.001),
							RandUtil.nextDouble(-0.001, 0.001)
					));
					build.setLifetime(RandUtil.nextInt(20, 40));
					build.setScaleFunction(new InterpFloatInOut(0.9f, 0.9f));
					build.setScale(RandUtil.nextFloat(0.1f, 0.3f));
				});

				BlockPos.MutableBlockPos mutable = entry.getKey().mutable();
				for (Direction facing : Direction.values()) {
					mutable.move(facing);

					BlockState adjState;
					if (!blockStateCache.containsKey(mutable)) {
						adjState = world.getBlockState(mutable);
						blockStateCache.put(mutable.immutable(), adjState);
					} else adjState = blockStateCache.get(mutable);

					if (!adjState.isAir() && adjState.getBlock() != ModBlocks.FAKE_AIR) {

						Vec3 directionOffsetVec = Vec3.atLowerCornerOf(facing.getOpposite().getNormal()).scale(0.5);
						Vec3 adjPos = Vec3.atLowerCornerOf(mutable).add(0.5, 0.5, 0.5).add(directionOffsetVec);

						for (Direction subFacing : getPerpendicularFacings(facing)) {
							mutable.move(subFacing);

							BlockState subState;
							if (!blockStateCache.containsKey(mutable)) {
								subState = world.getBlockState(mutable);
								blockStateCache.put(mutable.immutable(), subState);
							} else subState = blockStateCache.get(mutable);

							if (BlockUtils.isAnyAir(subState)) {
								Vec3 subPos = Vec3.atLowerCornerOf(mutable).add(0.5, 0.5, 0.5).add(directionOffsetVec);
								Vec3 midPointVec = new Vec3(
										(adjPos.x + subPos.x) / 2.0,
										(adjPos.y + subPos.y) / 2.0,
										(adjPos.z + subPos.z) / 2.0);
								Vec3 sub = subPos.subtract(adjPos);
								Direction adjSubFacing = Direction.getNearest((float) sub.x, (float) sub.y, (float) sub.z);
								Vec3 cross = Vec3.atLowerCornerOf(adjSubFacing.getNormal()).cross(Vec3.atLowerCornerOf(facing.getNormal())).normalize().scale(0.5);

								ParticleBuilder glitter = new ParticleBuilder(10);
								glitter.setRenderNormalLayer(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
								glitter.disableRandom();
								ParticleSpawner.spawn(glitter, world, new StaticInterp<>(midPointVec), 50, (int) duration, (aFloat, build) -> {
									build.setColor(Color.CYAN);
									//build.setAlphaFunction(new InterpFloatInOut(1f, 0.1f));
									build.setAlpha(RandUtil.nextFloat(0.3f, 0.7f));

									build.setPositionOffset(cross.scale(RandUtil.nextFloat(-1, 1)));
									build.setLifetime(RandUtil.nextInt(20, 40));
									build.setScaleFunction(new InterpFloatInOut(0.9f, 0.9f));
									build.setScale(RandUtil.nextFloat(0.2f, 0.5f));
								});
							}
							mutable.move(subFacing.getOpposite());
						}
					}
					mutable.move(facing.getOpposite());
				}
			}
		}
	}

	@Override
	public SpellData renderVisualization(Level world, ModuleInstanceEffect instance, SpellData data, SpellRing ring, float partialTicks) {
		if (ring.getParentRing() != null
				&& ring.getParentRing().getModule() != null
				&& ring.getParentRing().getModule() == ModuleRegistry.INSTANCE.getModule("event_collide_entity"))
			return data;

		BlockPos targetPos = data.getData(SpellData.DefaultKeys.BLOCK_HIT);
		Direction faceHit = data.getFaceHit();

		double area = ring.getAttributeValue(world, AttributeRegistry.AREA, data);
		double range = ring.getAttributeValue(world, AttributeRegistry.RANGE, data);

		if (faceHit != null && targetPos != null) {

			BlockState targetState = instance.getCachableBlockstate(world, targetPos, data);
			if (BlockUtils.isAnyAir(targetState)) return data;

			BlockPos.MutableBlockPos mutable = targetPos.mutable();

			faceHit = faceHit.getOpposite();

			int rangeTick = 0;
			while (rangeTick <= (int) range) {

				AABB bb = new AABB(Vec3.atLowerCornerOf(mutable), Vec3.atLowerCornerOf(mutable));
				switch (faceHit) {
					case DOWN:
					case UP:
						bb = bb.inflate(area + 1, 0, area + 1);
						break;
					case NORTH:
					case SOUTH:
						bb = bb.inflate(area + 1, area + 1, 0);
						break;
					case WEST:
					case EAST:
						bb = bb.inflate(0, area + 1, area + 1);
						break;
				}

				Set<BlockPos> edges = new HashSet<>();
				switch (faceHit) {
					case DOWN:
					case UP:
						for (int x = (int) bb.minX; x <= (int) bb.maxX; x++) {
							for (int z = (int) bb.minZ; z <= (int) bb.maxZ; z++) {
								if (x == (int) bb.maxX || x == (int) bb.minX) {
									edges.add(new BlockPos(x, mutable.getY(), z));
								} else if (z == (int) bb.minZ || z == (int) bb.maxZ) {
									edges.add(new BlockPos(x, mutable.getY(), z));
								}
							}
						}
						break;
					case NORTH:
					case SOUTH:
						for (int x = (int) bb.minX; x <= (int) bb.maxX; x++) {
							for (int y = (int) bb.minY; y <= (int) bb.maxY; y++) {
								if (y == (int) bb.maxY || y == (int) bb.minY) {
									edges.add(new BlockPos(x, y, mutable.getZ()));
								} else if (x == (int) bb.minX || x == (int) bb.maxX) {
									edges.add(new BlockPos(x, y, mutable.getZ()));
								}
							}
						}
						break;
					case WEST:
					case EAST:
						for (int z = (int) bb.minZ; z <= (int) bb.maxZ; z++) {
							for (int y = (int) bb.minY; y <= (int) bb.maxY; y++) {
								if (y == (int) bb.maxY || y == (int) bb.minY) {
									edges.add(new BlockPos(mutable.getX(), y, z));
								} else if (z == (int) bb.minZ || z == (int) bb.maxZ) {
									edges.add(new BlockPos(mutable.getX(), y, z));
								}
							}
						}
						break;
				}

				HashMap<BlockPos, BlockState> tmp = new HashMap<>();
				boolean fullAirPlane = true;
				for (BlockPos pos : BlockPos.betweenClosed((int) bb.minX, (int) bb.minY, (int) bb.minZ, (int) bb.maxX, (int) bb.maxY, (int) bb.maxZ)) {
					pos = pos.immutable();

					BlockState originalState = instance.getCachableBlockstate(world, pos, data);
					Block block = originalState.getBlock();

					if (edges.contains(pos)) continue;

					if (block != Blocks.AIR && block != Blocks.CAVE_AIR && block != Blocks.VOID_AIR) fullAirPlane = false;
					if (block == ModBlocks.FAKE_AIR) continue;
					if (world.getBlockEntity(pos) != null) continue;

					if (BlockUtils.isAnyAir(originalState)) continue;
					tmp.put(pos, originalState);
				}

				if (!fullAirPlane) {
					for (Map.Entry<BlockPos, BlockState> entry : tmp.entrySet()) {
						if (BlockUtils.isAnyAir(entry.getValue())) continue;

						BlockPos.MutableBlockPos mutable2 = entry.getKey().mutable();
						for (Direction facing : getPerpendicularFacings(faceHit)) {

							mutable2.move(facing);

							if (!tmp.containsKey(mutable2))
								RenderUtils.drawFaceOutline(mutable2, facing.getOpposite());

							mutable2.move(facing.getOpposite());
						}
					}
				} else break;

				mutable.move(faceHit);
				rangeTick++;
			}
		}

		return data;
	}
}
