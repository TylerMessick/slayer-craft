package com.messickmedia.slayercraft.net;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.breath.Style;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * One visual effect primitive, sent from the server to nearby players and drawn by FxClient as glowing 3D trails
 * and cube particles. Parameters per kind:
 * ARC    cx cy cz yawDeg radius arcDeg tilt light life
 * RING   cx cy cz radius vertical light
 * LINE   ax ay az bx by bz
 * CROSS  x y z size yawDeg
 * IMPACT x y z
 * SLAM   x y z radius
 * DRESS  x y z radius amount   (style particles around a point; style id may differ from the blade's)
 */
public record Fx(int kind, int style, float[] f) implements CustomPacketPayload {
    public static final int ARC = 0, RING = 1, LINE = 2, CROSS = 3, IMPACT = 4, SLAM = 5, DRESS = 6;

    public static final Type<Fx> TYPE = new Type<>(SlayerCraft.id("fx"));
    public static final StreamCodec<ByteBuf, Fx> CODEC = StreamCodec.of((buf, p) -> {
        VarInt.write(buf, p.kind);
        VarInt.write(buf, p.style);
        VarInt.write(buf, p.f.length);
        for (float v : p.f) buf.writeFloat(v);
    }, buf -> {
        int kind = VarInt.read(buf), style = VarInt.read(buf), n = Math.min(32, VarInt.read(buf));
        float[] f = new float[n];
        for (int i = 0; i < n; i++) f[i] = buf.readFloat();
        return new Fx(kind, style, f);
    });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(ServerLevel level, int kind, Style style, float... f) {
        PacketDistributor.sendToPlayersNear(level, null, f[0], f[1], f[2], 96, new Fx(kind, style.ordinal(), f));
    }
}
