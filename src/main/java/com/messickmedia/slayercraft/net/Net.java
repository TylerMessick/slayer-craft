package com.messickmedia.slayercraft.net;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.event.Actions;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Net {

    /** Server -> client: the player's full slayer data. */
    public record Sync(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(SlayerCraft.id("sync"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = ByteBufCodecs.COMPOUND_TAG.map(Sync::new, Sync::data);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client -> server: a key press. */
    public record Action(int action, int arg) implements CustomPacketPayload {
        public static final int UNLEASH = 0, PREV = 1, NEXT = 2, CONCENTRATE = 3, CROW = 4, SELECT = 5;
        public static final Type<Action> TYPE = new Type<>(SlayerCraft.id("action"));
        public static final StreamCodec<ByteBuf, Action> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Action::action, ByteBufCodecs.VAR_INT, Action::arg, Action::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Client -> server: start forging at a Swordsmith's Forge. */
    public record Forge(BlockPos pos, int style, int guard, int wrap) implements CustomPacketPayload {
        public static final Type<Forge> TYPE = new Type<>(SlayerCraft.id("forge"));
        public static final StreamCodec<FriendlyByteBuf, Forge> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Forge::pos, ByteBufCodecs.VAR_INT, Forge::style,
                ByteBufCodecs.VAR_INT, Forge::guard, ByteBufCodecs.VAR_INT, Forge::wrap, Forge::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("1");
        r.playToClient(Sync.TYPE, Sync.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientSink.accept(p.data())));
        r.playToClient(Fx.TYPE, Fx.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientSink.fx.accept(p)));
        r.playToServer(Action.TYPE, Action.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) Actions.handle(sp, p.action(), p.arg());
        }));
        r.playToServer(Forge.TYPE, Forge.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) Actions.forge(sp, p.pos(), p.style(), p.guard(), p.wrap());
        }));
    }

    public static void sync(ServerPlayer p, SlayerData d) {
        d.dirty = false;
        PacketDistributor.sendToPlayer(p, new Sync(d.serializeNBT(p.registryAccess())));
    }

    /** Indirection so the common payload handler never loads client classes on a server. */
    public static final class ClientSink {
        public static java.util.function.Consumer<CompoundTag> handler = t -> { };
        public static java.util.function.Consumer<Fx> fx = p -> { };

        static void accept(CompoundTag t) {
            handler.accept(t);
        }
    }

    private Net() {}
}
