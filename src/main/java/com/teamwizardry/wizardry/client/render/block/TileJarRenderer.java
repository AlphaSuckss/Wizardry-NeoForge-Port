package com.teamwizardry.wizardry.client.render.block;

import com.teamwizardry.wizardry.lib.core.client.ClientTickHandler;
import com.teamwizardry.wizardry.lib.features.animator.Easing;
import com.teamwizardry.wizardry.lib.features.tesr.TileRenderHandler;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.common.tile.TileJar;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Created by Demoniaque.
 */
@OnlyIn(Dist.CLIENT)
public class TileJarRenderer extends TileRenderHandler<TileJar> {

	private Vec3 from = Vec3.ZERO;
	private Vec3 to = Vec3.ZERO;
	private Easing easing = Easing.linear;
	private float start;
	private float duration;

	public TileJarRenderer(TileJar jar) {
		super(jar);
	}

	@Override
	public void render(float partialTicks, int destroyStage, float alpha) {
		if (tile.fairy == null) return;
		Vec3 pos = Vec3.atLowerCornerOf(tile.getPos()).add(0.5, 0.35, 0.5).add(flutter(ClientTickHandler.getTicks() + partialTicks));
		tile.fairy.render(tile.getWorld(), pos, pos, Vec3.atLowerCornerOf(tile.getBlockPos()));
	}

	/** The fairy goes from one place in the jar to the next. */
	private Vec3 flutter(float time) {
		if (time < start + duration && time >= start) return from.lerp(to, easing.invoke((time - start) / duration));

		boolean depressed = tile.fairy.isDepressed;
		double max = tile.fairy.handler.getMaxMana();
		float excitement = (float) (1 - (depressed || max <= 0 ? 0 : tile.fairy.handler.getMana() / max));
		from = to;
		to = new Vec3(RandUtil.nextDouble(-0.1, 0.1), RandUtil.nextDouble(-0.25, 0.25), RandUtil.nextDouble(-0.1, 0.1));
		easing = depressed ? Easing.linear : Easing.easeInQuint;
		start = time;
		duration = RandUtil.nextInt(1, 5) + RandUtil.nextFloat(10, 20) * excitement + (depressed ? RandUtil.nextFloat(100, 150) : 0);
		return from;
	}
}
