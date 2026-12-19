package com.teamwizardry.wizardry.common.network;

import java.util.Map;
import java.util.LinkedHashMap;
import com.teamwizardry.wizardry.lib.core.LibrarianLib;
import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.saving.SaveMethodGetter;
import com.teamwizardry.wizardry.lib.features.saving.SaveMethodSetter;
import com.teamwizardry.wizardry.api.spell.SpellData;
import com.teamwizardry.wizardry.api.spell.SpellRing;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;


/**
 * Created by Demoniaque.
 */
public class PacketRenderSpell extends PacketBase {

	public CompoundTag spellData;
	public SpellRing spellRing;

	/** The last rings from the server. Many effects send the same one every tick. Only used on the client. */
	private static final Map<CompoundTag, SpellRing> RINGS = new LinkedHashMap<>(64, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<CompoundTag, SpellRing> eldest) {
			return size() > 48;
		}
	};

	public PacketRenderSpell() {
	}

	public PacketRenderSpell(SpellData spellData, SpellRing spellRing) {
		this.spellData = spellData.serializeForClient();
		this.spellRing = spellRing;
	}

	@SaveMethodGetter(saveName = "module_saver")
	public CompoundTag getter() {
		CompoundTag compound = new CompoundTag();

		if (spellData == null || spellRing == null) return compound;

		compound.put("spell_data", spellData);
		compound.put("spell_ring", spellRing.serializeNBT());
		return compound;
	}

	@SaveMethodSetter(saveName = "module_saver")
	public void setter(CompoundTag compound) {
		if (compound.contains("spell_data")) spellData = compound.getCompound("spell_data");
		if (compound.contains("spell_ring")) spellRing = RINGS.computeIfAbsent(compound.getCompound("spell_ring"), SpellRing::deserializeRing);
	}

	@Override
	public void handle(MessageContext messageContext) {
		if (messageContext.side.isServer()) return;
		Level world = LibrarianLib.PROXY.getClientPlayer().level();
		if (world == null || spellRing == null || spellData == null) return;

		SpellData data = new SpellData();
		data.deserializeNBT(spellData);

		if (spellRing.getModule() != null) {
			spellRing.getModule().renderSpell(world, data, spellRing);
		}
	}
}
