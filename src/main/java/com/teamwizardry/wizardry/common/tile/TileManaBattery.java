package com.teamwizardry.wizardry.common.tile;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.block.IManaGenerator;
import com.teamwizardry.wizardry.api.block.TileManaNode;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaManager;
import com.teamwizardry.wizardry.api.util.ColorUtils;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.init.ModBlocks;
import com.teamwizardry.wizardry.init.ModTiles;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.math.interpolate.position.InterpBezier3D;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import com.teamwizardry.wizardry.lib.features.utilities.client.ClientRunnable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;
import java.util.List;

public class TileManaBattery extends TileManaNode implements IManaGenerator {
	public static final List<BlockPos> HOLDERS = List.of(new BlockPos(3, -1, 3), new BlockPos(-3, -1, 3), new BlockPos(3, -1, -3), new BlockPos(-3, -1, -3));

	@Save
	public boolean revealStructure = false;

	public TileManaBattery(BlockPos pos, BlockState state) {
		super(ModTiles.MANA_BATTERY, pos, state, 1000, 1000);
	}

	public boolean isCreative() {
		return getBlockState().is(ModBlocks.CREATIVE_MANA_BATTERY);
	}

	@Override
	public void update() {
		super.update();
		if (!isCreative() && !isStructureComplete()) return;
		if (!level.isClientSide) joinStructure(worldPosition, false, false);

		if (isCreative()) {
			ManaManager.forObject(getWizardryCap()).setMana(ManaManager.getMaxMana(getWizardryCap())).setBurnout(0).close();
			// It also works on its own, and then feeds the holders around it when it is part of the building.
			if (level.getGameTime() % 10 != 0) return;
		}
		if (!level.isClientSide)
			for (BlockPos relative : HOLDERS)
				if (level.getBlockEntity(worldPosition.offset(relative)) instanceof TileOrbHolder holder) holder.joinStructure(worldPosition, false, true);

		if (isCreative() || level.getGameTime() % 20 != 0 || ManaManager.isManaFull(getWizardryCap())) return;
		ManaManager.forObject(getWizardryCap()).addMana(5).removeBurnout(5).close();
		if (level.isClientSide) ClientRunnable.run(this::showGathering);
		else markDirty();
	}

	private void showGathering() {
		Vec3 from = Vec3.atLowerCornerWithOffset(worldPosition, 0.5, 1, 0.5);
		Vec3 to = from.add(RandUtil.nextDouble(-1, 1), -3, RandUtil.nextDouble(-1, 1));
		ParticleBuilder helix = new ParticleBuilder(200);
		helix.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
		helix.setAlphaFunction(new InterpFloatInOut(0.1f, 0.1f));
		ParticleSpawner.spawn(helix, level, new StaticInterp<>(to), 5, 0, (i, build) -> {
			build.setColor(ColorUtils.changeColorAlpha(new Color(0x0097FF), RandUtil.nextInt(50, 200)));
			build.setScale(RandUtil.nextFloat(0.3f, 0.8f));
			build.setPositionFunction(new InterpBezier3D(Vec3.ZERO, from.subtract(to), new Vec3(0, 5, 0), new Vec3(0, 1, 0)));
			build.setLifetime(RandUtil.nextInt(50, 60));
		});
	}
}
