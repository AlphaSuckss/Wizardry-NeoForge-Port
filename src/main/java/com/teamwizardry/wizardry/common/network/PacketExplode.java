package com.teamwizardry.wizardry.common.network;

import com.teamwizardry.wizardry.lib.core.LibrarianLib;
import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import com.teamwizardry.wizardry.lib.features.utilities.client.ClientRunnable;
import com.teamwizardry.wizardry.client.fx.LibParticles;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.*;

/**
 * Created by Demoniaque.
 */
public class PacketExplode extends PacketBase {

	@Save
	public Vec3 pos;
	@Save
	public Color color1;
	@Save
	public Color color2;
	@Save
	public double strengthUpwards;
	@Save
	public double strengthSideways;
	@Save
	public int amount;
	@Save
	public int lifeTime;
	@Save
	public int lifeTimeRange;
	@Save
	public boolean bounce;

	public PacketExplode() {
	}

	public PacketExplode(Vec3 pos, Color color1, Color color2, double strengthUpwards, double strengthSideways, int amount, int lifeTime, int lifeTimeRange, boolean bounce) {
		this.pos = pos;
		this.color1 = color1;
		this.color2 = color2;
		this.strengthUpwards = strengthUpwards;
		this.strengthSideways = strengthSideways;
		this.amount = amount;
		this.lifeTime = lifeTime;
		this.lifeTimeRange = lifeTimeRange;
		this.bounce = bounce;
	}

	@Override
	public void handle(MessageContext messageContext) {
		if (messageContext.side.isServer()) return;

		Level world = LibrarianLib.PROXY.getClientPlayer().level();
		if (world == null) return;

		ClientRunnable.run(new ClientRunnable() {
			@Override
			@OnlyIn(Dist.CLIENT)
			public void runIfClient() {
				//	LibParticles.ParticleExplosion.INSTANCE.spawn(lifeTime, lifeTimeRange, amount, pos, color1, color2, strengthUpwards, strengthSideways);
				LibParticles.EXPLODE(world, pos, color1, color2, strengthSideways, strengthUpwards, amount, lifeTime, lifeTimeRange, bounce);
			}
		});
	}
}
