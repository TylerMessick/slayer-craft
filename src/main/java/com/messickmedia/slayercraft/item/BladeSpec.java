package com.messickmedia.slayercraft.item;

import com.messickmedia.slayercraft.breath.Style;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** What a Nichirin blade was forged as: its breathing style (blade color), guard shape and handle wrap. */
public record BladeSpec(int style, int guard, int wrap) {
    public static final String[] GUARDS = {"Round", "Square", "Flame", "Flower"};
    public static final String[] WRAP_NAMES = {"Black", "Navy", "Crimson", "White", "Violet", "Forest", "Gold", "Teal"};
    public static final int[] GUARD_COLORS = {0xC9A23A, 0x2B2B31, 0xC8461E, 0xE696BE};
    public static final int[] WRAP_COLORS = {0x2A2A2E, 0x24356B, 0x9E1B2B, 0xE8E4D8, 0x5E3C8F, 0x2F6B3A, 0xC9A23A, 0x2C8C8C};

    public static final BladeSpec DEFAULT = new BladeSpec(0, 0, 0);

    public static final Codec<BladeSpec> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("style").forGetter(BladeSpec::style),
            Codec.INT.fieldOf("guard").forGetter(BladeSpec::guard),
            Codec.INT.fieldOf("wrap").forGetter(BladeSpec::wrap)
    ).apply(i, BladeSpec::new));

    public static final StreamCodec<ByteBuf, BladeSpec> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BladeSpec::style,
            ByteBufCodecs.VAR_INT, BladeSpec::guard,
            ByteBufCodecs.VAR_INT, BladeSpec::wrap,
            BladeSpec::new);

    public Style styleEnum() {
        return Style.byId(style);
    }

    public int guardColor() {
        return GUARD_COLORS[Math.floorMod(guard, GUARD_COLORS.length)];
    }

    public int wrapColor() {
        return WRAP_COLORS[Math.floorMod(wrap, WRAP_COLORS.length)];
    }
}
