package com.messickmedia.slayercraft.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** What a katana was forged as: the color of its handle wrap, and how well it was hammered (0 to 100). The blade is always black. */
public record BladeSpec(int wrap, int quality) {
    public static final int UNDYED = 0xD8D2C4, WATER_BLUE = 0x2F6FD0;
    public static final BladeSpec DEFAULT = new BladeSpec(UNDYED, 50);
    public static final Codec<BladeSpec> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("wrap").forGetter(BladeSpec::wrap),
            Codec.intRange(0, 100).fieldOf("quality").forGetter(BladeSpec::quality)).apply(i, BladeSpec::new));
    public static final StreamCodec<ByteBuf, BladeSpec> STREAM = StreamCodec.composite(
            ByteBufCodecs.INT, BladeSpec::wrap, ByteBufCodecs.VAR_INT, BladeSpec::quality, BladeSpec::new);

    /** At most 10% more damage, so skill still decides fights. */
    public float bonus() {
        return 1f + quality * 0.001f;
    }
}
