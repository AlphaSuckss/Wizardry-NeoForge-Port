package com.teamwizardry.wizardry.init.plugin;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.api.plugin.PluginContext;
import com.teamwizardry.wizardry.api.plugin.WizardryPlugin;
import com.teamwizardry.wizardry.common.core.fairytasks.FairyTaskBreakBlock;
import com.teamwizardry.wizardry.common.core.fairytasks.FairyTaskGrabItems;
import com.teamwizardry.wizardry.common.core.fairytasks.FairyTaskMove;
import net.minecraft.world.item.Items;
import net.minecraft.resources.ResourceLocation;

public class InternalWizardryPlugin implements WizardryPlugin {

	@Override
	public void onInit(PluginContext context) {
		context.addFairyTask(Wizardry.location("grab_items"), (stack, fairy) -> stack.getItem().equals(Items.APPLE), FairyTaskGrabItems::new);
		context.addFairyTask(Wizardry.location("move"), (stack, fairy) -> stack.getItem().equals(Items.RABBIT_FOOT), FairyTaskMove::new);
		context.addFairyTask(Wizardry.location("break_block"), (stack, fairy) -> stack.getItem().equals(Items.IRON_PICKAXE), FairyTaskBreakBlock::new);
	}
}
