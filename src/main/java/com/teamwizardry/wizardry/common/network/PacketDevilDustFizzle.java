package com.teamwizardry.wizardry.common.network;

import com.teamwizardry.wizardry.lib.core.LibrarianLib;
import com.teamwizardry.wizardry.lib.features.math.interpolate.StaticInterp;
import com.teamwizardry.wizardry.lib.features.math.interpolate.numeric.InterpFloatInOut;
import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.particle.ParticleBuilder;
import com.teamwizardry.wizardry.lib.features.particle.ParticleSpawner;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import com.teamwizardry.wizardry.lib.features.utilities.client.ClientRunnable;
import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.util.RandUtil;
import com.teamwizardry.wizardry.api.util.interp.InterpScale;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.awt.*;

/**
 * Created by Demoniaque.
 */
public class PacketDevilDustFizzle extends PacketBase {

	@Save
	public Vec3 pos;
	@Save
	public int tick;

	public PacketDevilDustFizzle() {
	}

	public PacketDevilDustFizzle(Vec3 pos, int tick) {
		this.pos = pos;
		this.tick = tick;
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
				ParticleBuilder glitter = new ParticleBuilder(30);
				glitter.setRender(Wizardry.location(NBTConstants.MISC.SPARKLE_BLURRED));
				glitter.enableMotionCalculation();
				glitter.setCollision(true);
				glitter.setCanBounce(true);

				ParticleSpawner.spawn(glitter, world, new StaticInterp<>(pos), 15, RandUtil.nextInt(10), (i, builder) -> {
					builder.setAcceleration(new Vec3(0, RandUtil.nextDouble(-0.05, -0.01), 0));
					builder.setColor(new Color(RandUtil.nextFloat(0.9f, 1), RandUtil.nextFloat(0, 0.25f), 0));
					builder.setAlphaFunction(new InterpFloatInOut(0.0f, RandUtil.nextFloat(1f, 0.3f)));
					builder.setScaleFunction(new InterpScale(RandUtil.nextFloat(0.3f, 1f), RandUtil.nextFloat(0, 0.2f)));
					Vec3 offset = new Vec3(RandUtil.nextDouble(-0.3, 0.3), RandUtil.nextDouble(-0.3, 0), RandUtil.nextDouble(-0.3, 0.3));
					builder.setPositionOffset(offset);
					builder.setLifetime(RandUtil.nextInt(20, 60));
					builder.setMotion(new Vec3(RandUtil.nextDouble(-0.1, 0.1), RandUtil.nextDouble(0.1, 0.5), RandUtil.nextDouble(-0.1, 0.1)));
				});
			}
		});
	}
}
