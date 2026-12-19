package com.teamwizardry.wizardry.common.network;

import net.minecraft.nbt.Tag;
import net.minecraft.nbt.StringTag;
import com.teamwizardry.wizardry.lib.features.helpers.NBTHelper;
import com.teamwizardry.wizardry.lib.features.network.PacketBase;
import com.teamwizardry.wizardry.lib.features.saving.Save;
import com.teamwizardry.wizardry.api.NBTConstants;
import com.teamwizardry.wizardry.api.spell.CommonWorktableModule;
import com.teamwizardry.wizardry.api.spell.module.ModuleInstance;
import com.teamwizardry.wizardry.init.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.ListTag;
import com.teamwizardry.wizardry.lib.features.network.MessageContext;

import java.util.List;
import java.util.Set;

/**
 * Created by Demoniaque.
 */
public class PacketSendSpellToBook extends PacketBase {

	@Save
	public ListTag commonModules;
	@Save
	public ListTag moduleList;

	public PacketSendSpellToBook() {
	}

	public PacketSendSpellToBook(List<List<ModuleInstance>> compiledSpell, Set<CommonWorktableModule> commonModules) {
		if (compiledSpell == null || commonModules == null) return;

		ListTag compiledList = new ListTag();
		for (List<ModuleInstance> moduleList : compiledSpell) {
			for (ModuleInstance module : moduleList)
				compiledList.add(module.serialize());
			// An empty name ends a chain.
			compiledList.add(StringTag.valueOf(""));
		}
		moduleList = compiledList;

		ListTag commonList = new ListTag();
		for (CommonWorktableModule commonModule : commonModules) {
			commonList.add(commonModule.serializeNBT());
		}
		this.commonModules = commonList;
	}

	@Override
	public void handle(MessageContext messageContext) {
		Player player = messageContext.getServerHandler().player();

		if (commonModules == null || moduleList == null || moduleList.size() > 4096) return;
		ListTag modules = CommonWorktableModule.clean(commonModules);
		ListTag spell = new ListTag();
		for (Tag base : moduleList)
			if (base instanceof StringTag name && (name.getAsString().isEmpty() || ModuleInstance.deserialize(name) != null)) spell.add(name);

		for (ItemStack stack : player.getInventory().items) {
			if (stack.getItem() == ModItems.BOOK) {

				NBTHelper.setList(stack, "common_modules", modules);
				NBTHelper.setList(stack, NBTConstants.NBT.SPELL, spell);
				NBTHelper.setBoolean(stack, "has_spell", true);
				NBTHelper.setInt(stack, "page", 0);
			}
		}
	}
}
