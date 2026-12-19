package com.teamwizardry.wizardry.common.module.effects.bounce;

import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;
import net.neoforged.api.distmarker.Dist;

public class PacketBounce extends PacketBase {

	public PacketBounce() {
	}

	@Override
	public void handle(MessageContext ctx) {
		if (BounceManager.INSTANCE.mayHaveBounced(ctx.getServerHandler().player())) ctx.getServerHandler().player().fallDistance = 0;
	}
}
