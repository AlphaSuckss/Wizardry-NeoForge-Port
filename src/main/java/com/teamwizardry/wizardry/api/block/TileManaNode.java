package com.teamwizardry.wizardry.api.block;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.capability.player.mana.CustomManaCapability;
import com.teamwizardry.wizardry.api.capability.player.mana.IManaCapability;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaModule;
import com.teamwizardry.wizardry.api.util.ColorUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.common.tile.TileCraftingPlate;
import com.teamwizardry.wizardry.common.tile.TileManaBattery;
import com.teamwizardry.wizardry.common.tile.TileOrbHolder;
import com.teamwizardry.wizardry.lib.features.base.block.tile.ITickable;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.math.interpolate.position.InterpBezier3D;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.saving.Module;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import com.teamwizardry.wizardry.lib.features.utilities.client.ClientRunnable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiPredicate;

/** A block that holds mana and passes it on to others nearby. */
public abstract class TileManaNode extends TileCachable implements ITickable {
	private static final List<SuckRule<?, ?>> SUCK_RULES = new ArrayList<>();

	static {
		// Between holders the mana evens out, except into and out of the structures that make it.
		addSuckRule(new SuckRule<>(0, 1, true, 1, TileOrbHolder.class, TileOrbHolder.class, (to, from) -> checkStructureCompat(to, from) && (!isInGenerator(from) || isInSameStructure(to, from))));
		addSuckRule(new SuckRule<>(0, 1, false, 1, TileOrbHolder.class, TileOrbHolder.class, (to, from) -> checkStructureCompat(to, from) && isInGenerator(from) && !isInSameStructure(to, from)));
		addSuckRule(new SuckRule<>(1, 1, false, 1, TileOrbHolder.class, TileManaBattery.class, TileManaNode::checkStructureCompat));
		addSuckRule(new SuckRule<>(1, 0.25, false, 4, TileCraftingPlate.class, TileOrbHolder.class, TileManaNode::checkStructureCompat));
	}

	@Module
	public ManaModule cap;

	@Save
	private boolean canSuckFromOutside = true;
	@Save
	private boolean canGiveToOutside = true;
	@Save
	@Nullable
	private BlockPos structurePos = null;

	private boolean structureComplete;
	private int structureCheck;
	/** The mana moves once for this many ticks at a time. */
	private static final int INTERVAL = 5;
	/** Where mana came from the last time, for the particles. */
	private final List<BlockPos> flows = new ArrayList<>();

	protected TileManaNode(BlockEntityType<?> type, BlockPos pos, BlockState state, double maxMana, double maxBurnout) {
		super(type, pos, state);
		cap = new ManaModule(new CustomManaCapability(maxMana, maxBurnout));
	}

	public static void addSuckRule(SuckRule<?, ?> suckRule) {
		SUCK_RULES.add(suckRule);
		SUCK_RULES.sort(Comparator.comparingInt(SuckRule::priority));
	}

	private static boolean isInGenerator(TileManaNode node) {
		return node.structurePos != null && node.level.getBlockEntity(node.structurePos) instanceof IManaGenerator;
	}

	private static boolean isInSameStructure(TileManaNode a, TileManaNode b) {
		return a.structurePos != null && a.structurePos.equals(b.structurePos);
	}

	private static boolean checkStructureCompat(TileManaNode to, TileManaNode from) {
		if (!from.isPartOfStructure()) return !to.isPartOfStructure();
		return isInSameStructure(to, from) || from.canGiveToOutside() && (!to.isPartOfStructure() || to.canSuckFromOutside());
	}

	@Override
	public void update() {
		if (!level.isClientSide && structurePos != null && isTurn(20) && !structurePos.equals(worldPosition)) leaveMissingStructure();
		if (suckManaAutomatically() && !getNear().isEmpty()) suckMana(getWizardryCap());
		if (!flows.isEmpty()) ClientRunnable.run(() -> flows.forEach(this::showFlow));
	}

	/** Not all blocks do their work in the same tick. */
	private boolean isTurn(int interval) {
		return Math.floorMod(level.getGameTime() + worldPosition.hashCode(), interval) == 0;
	}

	private void leaveMissingStructure() {
		if (!level.isLoaded(structurePos) || level.getBlockState(structurePos).getBlock() instanceof IStructure) return;
		structurePos = null;
		canSuckFromOutside = true;
		canGiveToOutside = true;
		markDirty();
	}

	/** Whether the structure around this block is complete. It is looked at twice a second. */
	protected boolean isStructureComplete() {
		if (--structureCheck <= 0) {
			structureCheck = 10;
			structureComplete = getBlockType() instanceof IStructure structure && structure.isComplete(level, worldPosition);
		}
		return structureComplete;
	}

	/** What {@link #isStructureComplete()} last found. */
	public boolean wasStructureComplete() {
		return structureComplete;
	}

	public boolean suckManaAutomatically() {
		return true;
	}

	/** Takes mana from nearby into the capability, which belongs to this block or to something in it. Returns how much. */
	public double suckMana(@Nullable IManaCapability cap) {
		if (!isTurn(INTERVAL)) return 0;
		flows.clear();
		if (cap == null || ManaManager.isManaFull(cap)) return 0;
		double total = 0;
		for (SuckRule<?, ?> rule : SUCK_RULES) {
			if (rule.to != getClass()) continue;
			int connections = 0;
			for (TileCachable near : getNear()) {
				if (near.getClass() != rule.from || near.isRemoved()) continue;
				TileManaNode from = (TileManaNode) near;
				double sucked = suckManaFrom(from, rule, cap);
				if (sucked <= 0) continue;
				total += sucked;
				from.onDrainedFrom(this);
				onSuckFrom(from);
				if (++connections > rule.connections) break;
			}
		}
		return total;
	}

	private double suckManaFrom(TileManaNode from, SuckRule<?, ?> rule, IManaCapability to) {
		IManaCapability theirs = from.getWizardryCap();
		if (theirs == null || theirs.getMana() <= 0 || ManaManager.isManaFull(to) || !rule.test(this, from)) return 0;
		double difference = theirs.getMana() - to.getMana();
		if (rule.equalize && (difference <= rule.amount || to.getMana() > 0 && theirs.getMana() / to.getMana() <= 1.2)) return 0;

		double wanted = Math.min(rule.amount * INTERVAL, to.getMaxMana() - to.getMana());
		if (rule.equalize) wanted = Math.min(wanted, difference / 2);
		double amount = from.drainMana(wanted);
		if (amount <= 0) return 0;
		ManaManager.forObject(to).addMana(amount).close();
		if (level.isClientSide) flows.add(from.getPos());
		else {
			setChanged();
			from.setChanged();
		}
		return amount;
	}

	private void showFlow(BlockPos from) {
		ParticleBuilder helix = new ParticleBuilder(200);
		helix.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		helix.setAlphaFunction(new InterpFloatInOut(0.1f, 0.1f));
		ParticleSpawner.spawn(helix, level, new StaticInterp<>(Vec3.atLowerCornerWithOffset(from, 0.5, 1, 0.5)), 1, 0, (i, build) -> {
			build.setColor(ColorUtils.changeColorAlpha(new Color(0x0097FF), RandUtil.nextInt(50, 200)));
			build.setScale(RandUtil.nextFloat(0.3f, 0.8f));
			build.setPositionFunction(new InterpBezier3D(Vec3.ZERO, Vec3.atLowerCornerOf(getPos().subtract(from)), new Vec3(0, 5, 0), new Vec3(0, -5, 0)));
			build.setLifetime(RandUtil.nextInt(50, 60));
		});
	}

	private double drainMana(double mana) {
		IManaCapability cap = getWizardryCap();
		if (cap == null) return 0;
		double amount = Mth.clamp(cap.getMana(), 0, mana);
		ManaManager.forObject(cap).removeMana(amount).close();
		return amount;
	}

	@Nullable
	public IManaCapability getWizardryCap() {
		return cap.getHandler();
	}

	public void onDrainedFrom(TileManaNode to) {
	}

	public void onSuckFrom(TileManaNode from) {
	}

	public boolean isPartOfStructure() {
		return structurePos != null;
	}

	@Nullable
	public BlockPos getStructurePos() {
		return structurePos;
	}

	/** Makes this block part of a structure. One that two of them share stays with the first. */
	public void joinStructure(BlockPos pos, boolean suckFromOutside, boolean giveToOutside) {
		if (structurePos != null && !structurePos.equals(pos)) return;
		if (pos.equals(structurePos) && canSuckFromOutside == suckFromOutside && canGiveToOutside == giveToOutside) return;
		structurePos = pos;
		canSuckFromOutside = suckFromOutside;
		canGiveToOutside = giveToOutside;
		markDirty();
	}

	public Vec3 getOffset() {
		return Vec3.ZERO;
	}

	public boolean canSuckFromOutside() {
		return canSuckFromOutside;
	}

	public boolean canGiveToOutside() {
		return canGiveToOutside;
	}

	/**
	 * Which kind of block takes mana from which other kind.
	 *
	 * @param priority    lower goes first
	 * @param amount      mana per tick
	 * @param equalize    only take mana from blocks that have more
	 * @param connections how many blocks it takes mana from at once
	 */
	public record SuckRule<K extends TileManaNode, T extends TileManaNode>(int priority, double amount, boolean equalize, int connections, Class<K> to, Class<T> from, BiPredicate<K, T> condition) {
		private boolean test(TileManaNode to, TileManaNode from) {
			return condition.test(this.to.cast(to), this.from.cast(from));
		}
	}
}
