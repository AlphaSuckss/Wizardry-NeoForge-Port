package com.teamwizardry.wizardry.common.network;

import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import com.teamwizardry.wizardry.api.LightningGenerator;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.RandUtilSeed;
import com.teamwizardry.wizardry.common.module.effects.lightning.LightningRenderer;
import net.minecraft.world.phys.Vec3;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;


/**
 * Created by Demoniaque.
 */
public class PacketRenderLightningBolt extends PacketBase {

	@Save
	public long seed;
	@Save
	public Vec3 from;
	@Save
	public Vec3 to;
	@Save
	public double offshootRange;
	
	public PacketRenderLightningBolt()
	{}

	public PacketRenderLightningBolt(long seed, Vec3 from, Vec3 to, double offshootRange) {
		this.from = from;
		this.to = to;
		this.seed = seed;
		this.offshootRange = offshootRange;
	}

	@Override
	public void handle(MessageContext messageContext) {
		LightningRenderer.addBolt(LightningGenerator.generate(new RandUtilSeed(seed), from, to, offshootRange), RandUtil.nextInt(20, 25));
	}
}
