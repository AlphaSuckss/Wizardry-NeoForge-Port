package com.teamwizardry.wizardry.lib.features.network;

/** A packet whose {@link com.teamwizardry.wizardry.lib.features.saving.Save} fields are sent automatically. Needs a constructor without arguments. */
public abstract class PacketBase {
	/** Runs on the main thread of the receiving side. */
	public abstract void handle(MessageContext context);
}
