package com.teamwizardry.wizardry.init;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.capability.player.mana.ManaData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Made at class load, so that items can use them in their properties before they are registered. */
public final class ModDataComponents {
	/** Replaces the old item damage values, such as empty and full orbs. */
	public static final DataComponentType<Integer> VARIANT = DataComponentType.<Integer>builder()
			.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT).build();
	/** Mana held by an item. */
	public static final DataComponentType<ManaData> MANA = DataComponentType.<ManaData>builder()
			.persistent(ManaData.CODEC).networkSynchronized(ManaData.STREAM_CODEC).build();

	private ModDataComponents() {
	}

	public static void register(RegisterEvent event) {
		event.register(Registries.DATA_COMPONENT_TYPE, Wizardry.location("variant"), () -> VARIANT);
		event.register(Registries.DATA_COMPONENT_TYPE, Wizardry.location("mana"), () -> MANA);
	}
}
