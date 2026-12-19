package com.teamwizardry.wizardry.common.module.effects.bounce;

import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class PacketAddBouncyBlock extends PacketBase {

	@Save
	public BlockPos pos;
	@Save
	public int time;

	public PacketAddBouncyBlock() {
	}

	public PacketAddBouncyBlock(Level world, BlockPos pos, int time) {

		this.pos = pos;
		this.time = time;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public void handle(MessageContext ctx) {
		if (pos == null) return;
		Level world = Minecraft.getInstance().level;
		BounceManager.INSTANCE.forBlock(world, pos, time);
		BounceBlockRenderer.addBounce(world, pos, time);
	}
}
