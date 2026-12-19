package com.teamwizardry.wizardry.api.capability.player.mana;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** The mana and burnout of an item. */
public record ManaData(double mana, double maxMana, double burnout, double maxBurnout) {
	public static final Codec<ManaData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.DOUBLE.optionalFieldOf("mana", 0.0).forGetter(ManaData::mana),
			Codec.DOUBLE.optionalFieldOf("max_mana", 100.0).forGetter(ManaData::maxMana),
			Codec.DOUBLE.optionalFieldOf("burnout", 0.0).forGetter(ManaData::burnout),
			Codec.DOUBLE.optionalFieldOf("max_burnout", 100.0).forGetter(ManaData::maxBurnout)
	).apply(i, ManaData::new));
	public static final StreamCodec<ByteBuf, ManaData> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.DOUBLE, ManaData::mana, ByteBufCodecs.DOUBLE, ManaData::maxMana,
			ByteBufCodecs.DOUBLE, ManaData::burnout, ByteBufCodecs.DOUBLE, ManaData::maxBurnout, ManaData::new);

	/** An empty store. */
	public static ManaData empty(double maxMana, double maxBurnout) {
		return new ManaData(0, maxMana, 0, maxBurnout);
	}
}
