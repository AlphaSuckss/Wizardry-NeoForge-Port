package com.teamwizardry.wizardry.common.block.fluid;

import com.teamwizardry.wizardry.Wizardry;
import com.teamwizardry.wizardry.init.ModTab;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

public final class ModFluids {
	public static ModFluid MANA;
	public static ModFluid NACRE;

	private ModFluids() {
	}

	/** Has to run while the registries are open, as blocks and fluids tie themselves to their registry when they are made. */
	public static void init() {
		if (MANA != null) return;
		MANA = new ModFluid("mana_fluid", "mana", FluidType.Properties.create().viscosity(500).density(200).temperature(310), 2, BlockFluidMana::new);
		NACRE = new ModFluid("nacre_fluid", "nacre", FluidType.Properties.create().viscosity(100000).density(3000).motionScale(0.002), 100, LiquidBlock::new);
	}

	public static void register(RegisterEvent event) {
		event.register(NeoForgeRegistries.Keys.FLUID_TYPES, helper -> {
			init();
			for (ModFluid fluid : List.of(MANA, NACRE)) helper.register(Wizardry.location(fluid.name), fluid.type);
		});
		event.register(Registries.FLUID, helper -> {
			init();
			for (ModFluid fluid : List.of(MANA, NACRE)) {
				helper.register(Wizardry.location(fluid.name), fluid.source);
				helper.register(Wizardry.location("flowing_" + fluid.name), fluid.flowing);
			}
		});
		event.register(Registries.ITEM, helper -> {
			for (ModFluid fluid : List.of(MANA, NACRE)) {
				fluid.bucket = new BucketItem(fluid.source, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1));
				helper.register(Wizardry.location(fluid.name + "_bucket"), fluid.bucket);
				ModTab.add(fluid.bucket);
			}
		});
	}

	/** All the parts of one fluid. */
	public static final class ModFluid {
		public final String name;
		public final String texture;
		public final FluidType type;
		public final FlowingFluid source;
		public final FlowingFluid flowing;
		private final BiFunction<FlowingFluid, BlockBehaviour.Properties, LiquidBlock> blockFactory;
		private LiquidBlock block;
		private Item bucket;

		private ModFluid(String name, String texture, FluidType.Properties properties, int tickRate, BiFunction<FlowingFluid, BlockBehaviour.Properties, LiquidBlock> blockFactory) {
			this.name = name;
			this.texture = texture;
			this.blockFactory = blockFactory;
			this.type = new FluidType(properties.descriptionId("fluid." + name).canDrown(false).canExtinguish(false).supportsBoating(false)
					.sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL).sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY));
			BaseFlowingFluid.Properties parts = new BaseFlowingFluid.Properties(() -> type, this::getSource, this::getFlowing).block(() -> block).bucket(() -> bucket).tickRate(tickRate);
			this.source = new BaseFlowingFluid.Source(parts);
			this.flowing = new BaseFlowingFluid.Flowing(parts);
		}

		private FlowingFluid getSource() {
			return source;
		}

		private FlowingFluid getFlowing() {
			return flowing;
		}

		public LiquidBlock getActualBlock() {
			return block;
		}

		public void addBlock(Map<String, Block> blocks) {
			block = blockFactory.apply(source, BlockBehaviour.Properties.of().mapColor(MapColor.WATER).replaceable().noCollission().strength(100).pushReaction(PushReaction.DESTROY).noLootTable().liquid().sound(SoundType.EMPTY));
			blocks.put(name, block);
		}
	}
}
