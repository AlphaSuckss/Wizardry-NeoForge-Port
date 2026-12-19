package com.teamwizardry.wizardry.common.network;

import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import com.teamwizardry.wizardry.client.core.CooldownHandler;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;


public class PacketSyncCooldown extends PacketBase {

	@Save
	public boolean resetMain;
	@Save
	public boolean resetOff;

	public PacketSyncCooldown() {
	}

	public PacketSyncCooldown(boolean resetMain, boolean resetOff) {
		this.resetMain = resetMain;
		this.resetOff = resetOff;
	}

	@Override
	public void handle(MessageContext ctx) {
		CooldownHandler.setResetMain(resetMain);
		CooldownHandler.setResetOff(resetOff);
	}
}
