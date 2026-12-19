package com.teamwizardry.wizardry.common.network;

import com.teamwizardry.wizardry.api.spell.CommonWorktableModule;
import com.teamwizardry.wizardry.common.tile.TileMagiciansWorktable;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;
import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.Set;

/** Sends the spell on the table to the server, which keeps it in the table. */
public class PacketSyncWorktable extends PacketBase {
	@Save
	public ListTag commonModules;
	@Save
	private BlockPos pos;

	public PacketSyncWorktable() {
	}

	public PacketSyncWorktable(BlockPos pos, @Nullable Set<CommonWorktableModule> commonModules) {
		this.pos = pos;
		if (commonModules == null) return;
		this.commonModules = new ListTag();
		for (CommonWorktableModule commonModule : commonModules) this.commonModules.add(commonModule.serializeNBT());
	}

	@Override
	public void handle(MessageContext ctx) {
		ServerPlayer player = ctx.getServerHandler().player();
		if (pos == null || !player.canInteractWithBlock(pos, 8) || !(player.level().getBlockEntity(pos) instanceof TileMagiciansWorktable table)) return;
		ListTag modules = CommonWorktableModule.clean(commonModules);
		table.setCommonModules(modules);
		if (table.linkedTable != null && player.level().getBlockEntity(table.linkedTable) instanceof TileMagiciansWorktable sister) sister.setCommonModules(modules.copy());
	}
}
