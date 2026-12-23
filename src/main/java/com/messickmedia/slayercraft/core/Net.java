package com.messickmedia.slayercraft.core;

import com.messickmedia.slayercraft.SlayerCraft;
import com.messickmedia.slayercraft.breath.Forms;
import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.combat.Path;
import com.messickmedia.slayercraft.combat.Duel;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.StrayDemon;
import com.messickmedia.slayercraft.entity.BreathTeacher;
import com.messickmedia.slayercraft.item.NichirinKatana;
import com.messickmedia.slayercraft.anim.SlayerClips;
import com.messickmedia.slayercraft.anim.Ef;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Events only: the server says what started and where; each client draws and moves the rest itself. */
public final class Net {
    // client -> server actions
    public static final int CAST = 0, CARRY = 1, CLASH = 2, LEARN = 3, SHOW = 4, SELECT = 5, STYLE = 7, ASK = 8, MISSION = 9, TRAVEL = 10, TRAIN = 11, CHOOSE = 12;
    // one-shot effects
    public static final int FX_HIT = 0, FX_CLASH = 1, FX_BREAK = 2, FX_NECK = 3, FX_ASH = 4, FX_BURN = 5, FX_LEARN = 6, FX_FORGE = 7, FX_SLAM = 8, FX_HOWL = 9, FX_LOST = 10, FX_AMBUSH = 11, FX_HAND = 12, FX_ARMS = 13, FX_RISE = 14, FX_LEAP = 15, FX_BOLT = 16, FX_WILT = 17, FX_BIND = 18, FX_TRAIN = 19, FX_TRICK = 20, FX_ASLEEP = 21, FX_ROLL = 22, FX_SLIP = 23, FX_TURN = 24, FX_FEED = 25, FX_ROT = 26, FX_HOLD = 27, FX_MARK = 28;

    public record Act(int action, int arg) implements CustomPacketPayload {
        static final Type<Act> TYPE = new Type<>(SlayerCraft.id("act"));
        static final StreamCodec<ByteBuf, Act> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Act::action, ByteBufCodecs.VAR_INT, Act::arg, Act::new);
        @Override public Type<Act> type() { return TYPE; }
    }

    public record Sync(CompoundTag tag) implements CustomPacketPayload {
        static final Type<Sync> TYPE = new Type<>(SlayerCraft.id("sync"));
        static final StreamCodec<ByteBuf, Sync> CODEC = ByteBufCodecs.COMPOUND_TAG.map(Sync::new, Sync::tag);
        @Override public Type<Sync> type() { return TYPE; }
    }

    /** Someone began a form; step counts how often the First Form of Thunder has followed itself. */
    public record Began(int entity, int form, float yaw, int step) implements CustomPacketPayload {
        static final Type<Began> TYPE = new Type<>(SlayerCraft.id("form"));
        static final StreamCodec<ByteBuf, Began> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Began::entity, ByteBufCodecs.VAR_INT, Began::form, ByteBufCodecs.FLOAT, Began::yaw, ByteBufCodecs.VAR_INT, Began::step, Began::new);
        @Override public Type<Began> type() { return TYPE; }
    }

    public record Fx(int kind, int entity, float x, float y, float z, float power) implements CustomPacketPayload {
        static final Type<Fx> TYPE = new Type<>(SlayerCraft.id("fx"));
        static final StreamCodec<ByteBuf, Fx> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Fx::kind, ByteBufCodecs.VAR_INT, Fx::entity, ByteBufCodecs.FLOAT, Fx::x,
                ByteBufCodecs.FLOAT, Fx::y, ByteBufCodecs.FLOAT, Fx::z, ByteBufCodecs.FLOAT, Fx::power, Fx::new);
        @Override public Type<Fx> type() { return TYPE; }
    }

    /** What a player wears at the hip or back (wrap = -1: no katana), whether a crow follows him, and his rank (-1: none; from 100 on, how high he stands as a demon). body: his nature, and from 8 on the mark (8 asleep, 16 awake), and from 32 on the breathing he uses. */
    public record Worn(int entity, int wrap, boolean back, boolean crow, int rank, int body) implements CustomPacketPayload {
        public int nature() { return body & 7; }
        public boolean demon() { return nature() != SlayerData.HUMAN; }
        /** Breathes as a demon does. */
        public boolean dark() { return nature() == SlayerData.DARK; }
        public boolean marked() { return (body & 24) != 0; }
        public boolean awake() { return (body & 16) != 0; }
        public Style style() { return Style.byId(body >> 5); }

        static final Type<Worn> TYPE = new Type<>(SlayerCraft.id("worn"));
        static final StreamCodec<ByteBuf, Worn> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Worn::entity, ByteBufCodecs.INT, Worn::wrap, ByteBufCodecs.BOOL, Worn::back, ByteBufCodecs.BOOL, Worn::crow, ByteBufCodecs.INT, Worn::rank, ByteBufCodecs.VAR_INT, Worn::body, Worn::new);
        @Override public Type<Worn> type() { return TYPE; }
    }

    /** Clash follow-up window in ticks; 0 = won. */
    public record Window(int ticks, int chain) implements CustomPacketPayload {
        static final Type<Window> TYPE = new Type<>(SlayerCraft.id("window"));
        static final StreamCodec<ByteBuf, Window> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Window::ticks, ByteBufCodecs.VAR_INT, Window::chain, Window::new);
        @Override public Type<Window> type() { return TYPE; }
    }

    public record Talk(int entity, String line) implements CustomPacketPayload {
        static final Type<Talk> TYPE = new Type<>(SlayerCraft.id("talk"));
        static final StreamCodec<ByteBuf, Talk> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Talk::entity, ByteBufCodecs.STRING_UTF8, Talk::line, Talk::new);
        @Override public Type<Talk> type() { return TYPE; }
    }

    public record Refused(int why, int form) implements CustomPacketPayload {
        static final Type<Refused> TYPE = new Type<>(SlayerCraft.id("refused"));
        static final StreamCodec<ByteBuf, Refused> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Refused::why, ByteBufCodecs.VAR_INT, Refused::form, Refused::new);
        @Override public Type<Refused> type() { return TYPE; }
    }

    /** A bank of mist settles on the ground. */
    public record Mist(float x, float y, float z, float r, int life) implements CustomPacketPayload {
        static final Type<Mist> TYPE = new Type<>(SlayerCraft.id("mist"));
        static final StreamCodec<ByteBuf, Mist> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Mist::x, ByteBufCodecs.FLOAT, Mist::y, ByteBufCodecs.FLOAT, Mist::z, ByteBufCodecs.FLOAT, Mist::r, ByteBufCodecs.VAR_INT, Mist::life, Mist::new);
        @Override public Type<Mist> type() { return TYPE; }
    }

    /** A piece of a Blood Demon Art: what it looks like, whose it is or whom it holds, from where to where, how big, how long until it bites and how long it lasts after. */
    public record Art(int look, int entity, Vec3 a, Vec3 b, float size, int delay, int life) implements CustomPacketPayload {
        static final Type<Art> TYPE = new Type<>(SlayerCraft.id("art"));
        static final StreamCodec<ByteBuf, Art> CODEC = StreamCodec.of((b, m) -> {
            b.writeByte(m.look);
            b.writeInt(m.entity);
            for (Vec3 v : new Vec3[]{m.a, m.b}) { b.writeFloat((float) v.x); b.writeFloat((float) v.y); b.writeFloat((float) v.z); }
            b.writeFloat(m.size);
            b.writeShort(m.delay);
            b.writeShort(m.life);
        }, b -> new Art(b.readByte(), b.readInt(), new Vec3(b.readFloat(), b.readFloat(), b.readFloat()), new Vec3(b.readFloat(), b.readFloat(), b.readFloat()), b.readFloat(), b.readShort(), b.readShort()));
        @Override public Type<Art> type() { return TYPE; }
    }

    /** Someone is training: what, how far along, out of how many. */
    public record Drilling(int entity, int kind, int count, int most) implements CustomPacketPayload {
        static final Type<Drilling> TYPE = new Type<>(SlayerCraft.id("drill"));
        static final StreamCodec<ByteBuf, Drilling> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Drilling::entity, ByteBufCodecs.VAR_INT, Drilling::kind, ByteBufCodecs.VAR_INT, Drilling::count, ByteBufCodecs.VAR_INT, Drilling::most, Drilling::new);
        @Override public Type<Drilling> type() { return TYPE; }
    }

    /** Something between two players: Squads has the list. */
    public record Social(int what, java.util.UUID who) implements CustomPacketPayload {
        static final Type<Social> TYPE = new Type<>(SlayerCraft.id("social"));
        static final StreamCodec<ByteBuf, Social> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Social::what, net.minecraft.core.UUIDUtil.STREAM_CODEC, Social::who, Social::new);
        @Override public Type<Social> type() { return TYPE; }
    }

    /** The squad, where everyone in it is, and who is asking for something. */
    public record Band(CompoundTag tag) implements CustomPacketPayload {
        static final Type<Band> TYPE = new Type<>(SlayerCraft.id("band"));
        static final StreamCodec<ByteBuf, Band> CODEC = ByteBufCodecs.COMPOUND_TAG.map(Band::new, Band::tag);
        @Override public Type<Band> type() { return TYPE; }
    }

    /** Filled in by the client, so a dedicated server never touches client classes. */
    public interface Client {
        void sync(CompoundTag tag);
        void form(int entity, Form f, float yaw, int step);
        void fx(Fx fx);
        void worn(Worn w);
        void window(int ticks, int chain);
        void talk(int entity, String line);
        void refused(int why, Form f);
        void mist(Mist m);
        void band(CompoundTag tag);
        void drill(Drilling d);
        void art(Art a);
        /** Who this client's own player is dueling, or null. */
        java.util.UUID foe();
        /** Whether this player is a demon, as far as this client has been told. */
        boolean demon(net.minecraft.world.entity.player.Player p);
    }

    public static Client client;

    public static void init(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("9");
            r.playToServer(Act.TYPE, Act.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) act(p, m); });
            r.playToClient(Sync.TYPE, Sync.CODEC, (m, c) -> client.sync(m.tag));
            r.playToClient(Began.TYPE, Began.CODEC, (m, c) -> client.form(m.entity, Form.byId(m.form), m.yaw, m.step));
            r.playToClient(Fx.TYPE, Fx.CODEC, (m, c) -> client.fx(m));
            r.playToClient(Worn.TYPE, Worn.CODEC, (m, c) -> client.worn(m));
            r.playToClient(Window.TYPE, Window.CODEC, (m, c) -> client.window(m.ticks, m.chain));
            r.playToClient(Talk.TYPE, Talk.CODEC, (m, c) -> client.talk(m.entity, m.line));
            r.playToClient(Refused.TYPE, Refused.CODEC, (m, c) -> client.refused(m.why, Form.byId(m.form)));
            r.playToServer(Social.TYPE, Social.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) com.messickmedia.slayercraft.world.Squads.act(p, m.what, m.who); });
            r.playToClient(Drilling.TYPE, Drilling.CODEC, (m, c) -> client.drill(m));
            r.playToClient(Art.TYPE, Art.CODEC, (m, c) -> client.art(m));
            r.playToClient(Band.TYPE, Band.CODEC, (m, c) -> client.band(m.tag));
            r.playToClient(Mist.TYPE, Mist.CODEC, (m, c) -> client.mist(m));
        });
    }

    private static void act(ServerPlayer p, Act m) {
        SlayerData d = Reg.data(p);
        switch (m.action) {
            case CAST -> {
                Form f = Form.byId(m.arg);
                int why = Forms.cast(p, f);
                if (why != Forms.OK) PacketDistributor.sendToPlayer(p, new Refused(why, f.ordinal()));
            }
            case SELECT -> {
                if (Form.byId(m.arg).style == d.style) d.choose(Form.byId(m.arg));
                d.dirty = true;
            }
            case STYLE -> {
                // only ever a breathing he picked by name and said yes to
                Style s = Style.byId(m.arg);
                if (d.usable(s) && d.forms(s) > 0 && p.level().getGameTime() >= d.busyUntil) Path.use(p, s);
            }
            case ASK -> {
                for (BreathTeacher t : p.level().getEntitiesOfClass(BreathTeacher.class, p.getBoundingBox().inflate(8))) {
                    com.messickmedia.slayercraft.world.Teachers.pointTo(p, Style.byId(m.arg));
                    return;
                }
            }
            case CHOOSE -> com.messickmedia.slayercraft.combat.Kin.choose(p, m.arg);
            case TRAIN -> com.messickmedia.slayercraft.combat.Training.beat(p, m.arg);
            case TRAVEL -> {
                for (BreathTeacher t : p.level().getEntitiesOfClass(BreathTeacher.class, p.getBoundingBox().inflate(8))) {
                    t.travel(p, m.arg);
                    return;
                }
            }
            case CARRY -> {
                d.carryBack = !d.carryBack;
                d.dirty = true;
                Forms.sound(p, Reg.KATANA_SHEATHE, 0.6f, 1.1f);
                wornIfChanged(p, d);
            }
            case CLASH -> {
                if (d.asleep > p.level().getGameTime()) com.messickmedia.slayercraft.entity.Arts.stir(p, 9);
                else Duel.clashFollowUp(p);
            }
            case MISSION -> {
                if (m.arg < 0 || m.arg >= com.messickmedia.slayercraft.data.Mission.values().length) com.messickmedia.slayercraft.world.Missions.drop(p);
                else com.messickmedia.slayercraft.world.Missions.accept(p, com.messickmedia.slayercraft.data.Mission.values()[m.arg]);
            }
            case LEARN, SHOW -> {
                for (BreathTeacher t : p.level().getEntitiesOfClass(BreathTeacher.class, p.getBoundingBox().inflate(8))) {
                    if (m.action == LEARN) t.teach(p, m.arg != 0);
                    else t.show(p, m.arg);
                    return;
                }
            }
            default -> { }
        }
    }

    public static void sync(ServerPlayer p, SlayerData d) {
        d.dirty = false;
        PacketDistributor.sendToPlayer(p, new Sync(d.serializeNBT(p.registryAccess())));
    }

    public static void form(LivingEntity e, Form f, int step) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(e, new Began(e.getId(), f.ordinal(), e.getYRot(), step));
    }

    /** He rolls: the way his body faces, and whether he goes backward. */
    public static void rollFx(ServerPlayer p, float yaw, boolean back) { fx(p.serverLevel(), FX_ROLL, p.getId(), p.position(), net.minecraft.util.Mth.wrapDegrees(yaw) + (back ? 1000 : 0)); }
    public static void slipFx(ServerPlayer p) { fx(p.serverLevel(), FX_SLIP, p.getId(), p.position().add(0, .8, 0), 1); }

    public static void art(ServerLevel l, int look, int who, Vec3 a, Vec3 b, float size, int delay, int life) {
        PacketDistributor.sendToPlayersNear(l, null, a.x, a.y, a.z, 72, new Art(look, who, a, b, size, delay, life));
    }

    /** Asleep for this many ticks; 0: awake again. Only he needs to know. */
    public static void asleep(ServerPlayer p, int ticks) { PacketDistributor.sendToPlayer(p, new Fx(FX_ASLEEP, p.getId(), 0, 0, 0, ticks)); }

    private static void fx(ServerLevel l, int kind, int entity, Vec3 at, float power) {
        PacketDistributor.sendToPlayersNear(l, null, at.x, at.y, at.z, 64, new Fx(kind, entity, (float) at.x, (float) at.y, (float) at.z, power));
    }

    public static void hitFx(ServerPlayer by, LivingEntity t, Form f) {
        fx(by.serverLevel(), FX_HIT, t.getId(), t.position().add(0, t.getBbHeight() * 0.6, 0), f.ordinal() + (Reg.data(by).dark() ? 1000 : 0));
    }

    public static void clashFx(ServerLevel l, Vec3 at, int chain) { fx(l, FX_CLASH, -1, at, chain); }

    /** Hot scale flying off the anvil. */
    public static void forgeFx(ServerLevel l, Vec3 at, int grade) { fx(l, FX_FORGE, -1, at, grade); }

    public static void slamFx(ServerLevel l, Vec3 at) { fx(l, FX_SLAM, -1, at, 1); }

    public static void howlFx(StrayDemon d) { fx((ServerLevel) d.level(), FX_HOWL, d.getId(), d.position().add(0, d.getBbHeight() * 0.85, 0), 1); }

    /** The ground opens here, and a hand comes up `delay` ticks later. The size travels in the fraction. */
    public static void handFx(ServerLevel l, Vec3 at, int delay, float r) { fx(l, FX_HAND, -1, at, delay + Math.min(.99f, r * .4f)); }

    /** Lightning goes from one demon to the next. */
    public static void leapFx(ServerPlayer by, LivingEntity from, LivingEntity to) { fx(by.serverLevel(), FX_LEAP, to.getId(), from.position().add(0, from.getBbHeight() * .6, 0), 2); }

    /** 0 the blood takes him, 1 he is stronger for it, 2 he has chosen. */
    public static void turnFx(ServerPlayer p, int what) { fx(p.serverLevel(), FX_TURN, p.getId(), p.position(), what); }
    /** What was in a dead man goes to whoever killed him. */
    public static void feedFx(ServerPlayer p, LivingEntity from) { fx(p.serverLevel(), FX_FEED, p.getId(), from.position().add(0, 1, 0), 1); }
    public static void rotFx(LivingEntity t, int style, boolean jumps) { fx((ServerLevel) t.level(), FX_ROT, t.getId(), t.position().add(0, t.getBbHeight() * .5, 0), style + (jumps ? 100 : 0)); }
    /** Bones close round it. */
    public static void holdFx(LivingEntity t, int ticks) { fx((ServerLevel) t.level(), FX_HOLD, t.getId(), t.position(), ticks); }
    public static void markFx(ServerPlayer p) { fx(p.serverLevel(), FX_MARK, p.getId(), p.position(), 0); }
    public static void openFx(LivingEntity e) { fx((ServerLevel) e.level(), FX_BREAK, e.getId(), e.position().add(0, 1.2, 0), 1); }

    public static void leapFx(StrayDemon from, StrayDemon to) { fx((ServerLevel) to.level(), FX_LEAP, to.getId(), from.position().add(0, from.getBbHeight() * .6, 0), 1); }

    /** It strikes here. how: 0 along the ground from his blade and down, 1 only down. */
    public static void boltFx(ServerLevel l, LivingEntity by, Vec3 at, int how) { fx(l, FX_BOLT, by.getId(), at, how); }

    /** The poison has it. */
    public static void wiltFx(StrayDemon d) { fx((ServerLevel) d.level(), FX_WILT, d.getId(), d.position(), d.getScale()); }

    /** Coils close on it for this many ticks. */
    public static void bindFx(StrayDemon d, int ticks) { fx((ServerLevel) d.level(), FX_BIND, d.getId(), d.position(), ticks); }

    public static void drill(ServerPlayer p, com.messickmedia.slayercraft.data.Drill k, int count, int most) { PacketDistributor.sendToPlayer(p, new Drilling(p.getId(), k.ordinal(), count, most)); }

    /** 0 a breath let go, 1 to 1.2 a gourd, 2 off the stone, 3 into it, 4 through it. */
    public static void trainFx(ServerLevel l, ServerPlayer p, Vec3 at, float what) { fx(l, FX_TRAIN, p.getId(), at, what); }

    public static void band(ServerPlayer p, CompoundTag t) { PacketDistributor.sendToPlayer(p, new Band(t)); }

    /** 0 a black pool opens, 1 something comes out of it, 2 a tongue goes out to here, 3 something is spat to here. */
    public static void trickFx(StrayDemon d, Vec3 at, int what) { fx((ServerLevel) d.level(), FX_TRICK, d.getId(), at, what); }

    /** A pair of arms comes off. */
    public static void armsFx(StrayDemon d, int left) { fx((ServerLevel) d.level(), FX_ARMS, d.getId(), d.position().add(0, d.getBbHeight() * .7, 0), left); }

    public static void riseFx(StrayDemon d) { fx((ServerLevel) d.level(), FX_RISE, d.getId(), d.position(), d.getScale()); }

    public static void mist(ServerLevel l, Vec3 at, float r, int life) {
        PacketDistributor.sendToPlayersNear(l, null, at.x, at.y, at.z, 72, new Mist((float) at.x, (float) at.y, (float) at.z, r, life));
    }

    /** It has lost its prey. */
    public static void lostFx(StrayDemon d) { fx((ServerLevel) d.level(), FX_LOST, d.getId(), d.position().add(0, d.getBbHeight() * d.getScale() + 0.35, 0), 1); }

    public static void ambushFx(StrayDemon d) { fx((ServerLevel) d.level(), FX_AMBUSH, d.getId(), d.position().add(0, d.getBbHeight() * 0.6, 0), 1); }

    public static void breakFx(StrayDemon d) { fx((ServerLevel) d.level(), FX_BREAK, d.getId(), d.position().add(0, 1.2 * d.getScale(), 0), 1); }

    public static void neckFx(StrayDemon d, Entity by, boolean mercy) {
        double a = Math.atan2(d.getZ() - by.getZ(), d.getX() - by.getX());
        fx((ServerLevel) d.level(), FX_NECK, d.getId(), d.position().add(0, 1.55 * d.getScale(), 0), (float) a + (mercy ? 100 : 0));
    }

    public static void ashFx(StrayDemon d, int ticks) { fx((ServerLevel) d.level(), FX_ASH, d.getId(), d.position(), ticks); }

    public static void burnFx(LivingEntity d) { fx((ServerLevel) d.level(), FX_BURN, d.getId(), d.position().add(0, 1, 0), 1); }

    public static void learnFx(ServerPlayer p) { fx(p.serverLevel(), FX_LEARN, p.getId(), p.position(), Reg.data(p).style.ordinal()); }

    public static void clashWindow(ServerPlayer p, int ticks, int chain) { PacketDistributor.sendToPlayer(p, new Window(ticks, chain)); }

    public static void teacher(ServerPlayer p, BreathTeacher t, String line) { PacketDistributor.sendToPlayer(p, new Talk(t.getId(), line)); }

    // ---------------------------------------------------------------- the worn katana
    private static Worn wornOf(ServerPlayer p) {
        ItemStack found = NichirinKatana.is(p.getMainHandItem()) ? p.getMainHandItem() : NichirinKatana.is(p.getOffhandItem()) ? p.getOffhandItem() : ItemStack.EMPTY;
        for (int i = 0; found.isEmpty() && i < 36; i++) if (NichirinKatana.is(p.getInventory().getItem(i))) found = p.getInventory().getItem(i);
        return new Worn(p.getId(), found.isEmpty() ? -1 : NichirinKatana.spec(found).wrap(), Reg.data(p).carryBack, Reg.data(p).slayer(), rankOf(Reg.data(p)), Reg.data(p).nature | (Reg.data(p).marked() ? Reg.data(p).markAwake ? 16 : 8 : 0) | Reg.data(p).style.ordinal() << 5);
    }

    public static int rankOf(SlayerData d) { return !d.slayer() ? -1 : d.demon() ? 100 + d.standing().ordinal() : d.rank().ordinal(); }

    public static void worn(ServerPlayer seen, ServerPlayer by) { PacketDistributor.sendToPlayer(by, wornOf(seen)); }

    public static void wornIfChanged(ServerPlayer p, SlayerData d) {
        Worn w = wornOf(p);
        boolean drawn = NichirinKatana.holding(p);
        int hash = w.hashCode() * 2 + (drawn ? 1 : 0);
        if (hash == d.wornHash) return;
        boolean first = d.wornHash == Integer.MIN_VALUE, was = (d.wornHash & 1) != 0;
        d.wornHash = hash;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, w);
        if (first) return;
        if (drawn && !was) {
            Ef.battleStance(p);
            Forms.sound(p, Reg.KATANA_DRAW, 0.8f, 1f);
            if (d.carryBack) SlayerClips.play(p, "draw_back");
        } else if (!drawn && was && w.wrap != -1) Forms.sound(p, Reg.KATANA_SHEATHE, 0.7f, 1f);
    }

    private Net() {}
}
