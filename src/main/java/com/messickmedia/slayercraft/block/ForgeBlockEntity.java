package com.messickmedia.slayercraft.block;

import com.messickmedia.slayercraft.combat.Path;
import com.messickmedia.slayercraft.core.Reg;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinKatana;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Three ingots, five hammer blows in time with the steel, a quench, and string for the wrap. */
public class ForgeBlockEntity extends BlockEntity {
    public enum Step { INGOTS, HEAT, HAMMER, QUENCH, WRAP }

    public static final int INGOTS = 3, BLOWS = 5, HEAT_TICKS = 60, QUENCH_TICKS = 30, COOLS_AFTER = 240;
    public static final float GOOD = 0.085f, PERFECT = 0.032f;

    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> WRAPS =
            net.minecraft.tags.ItemTags.create(com.messickmedia.slayercraft.SlayerCraft.id("handle_wraps"));

    private Step step = Step.INGOTS;
    private int ingots, blows, score, lastGrade;
    private long since;

    public ForgeBlockEntity(BlockPos p, BlockState s) {
        super(Reg.FORGE_ENTITY.get(), p, s);
    }

    public Step step() { return step; }
    public int ingots() { return ingots; }
    public int blows() { return blows; }
    /** 0 = off the beat, 1 = good, 2 = perfect. */
    public int lastGrade() { return lastGrade; }

    public float age(float partial) {
        return level == null ? 0 : Math.max(0, level.getGameTime() - since + partial);
    }

    /** The heat runs up and down the blade; strike where it glows. Each blow it moves faster. */
    public float marker(float age) {
        float period = 34 - blows * 3f, x = (age % (2 * period)) / period;
        return x <= 1 ? x : 2 - x;
    }

    public float zone() {
        int h = (int) (worldPosition.asLong() * 31 + blows * 0x9E3779B1);
        h ^= h >>> 15;
        return 0.28f + ((h & 0xFFFF) / 65535f) * 0.5f;
    }

    private void go(Step s) {
        step = s;
        since = level.getGameTime();
        sync();
    }

    private void sync() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    /** Returns true when the click meant something here. */
    boolean use(Player p, ItemStack held) {
        boolean server = level instanceof ServerLevel;
        switch (step) {
            case INGOTS -> {
                if (!held.is(Reg.SCARLET_INGOT.get())) {
                    if (server) hint(p, "message.slayercraft.forge.ingots", INGOTS - ingots);
                    return true;
                }
                if (!server) return true;
                held.consume(1, p);
                sound(SoundEvents.IRON_GOLEM_REPAIR, 0.6f, 1.4f);
                if (++ingots >= INGOTS) {
                    ingots = 0;
                    blows = score = lastGrade = 0;
                    sound(SoundEvents.FIRECHARGE_USE, 0.5f, 0.8f);
                    go(Step.HEAT);
                } else sync();
                return true;
            }
            case HAMMER -> {
                if (!server) return true;
                blow((ServerPlayer) p);
                return true;
            }
            case WRAP -> {
                if (!held.is(WRAPS)) {
                    if (server) hint(p, "message.slayercraft.forge.string", 0);
                    return true;
                }
                if (!server) return true;
                held.consume(1, p);
                ItemStack katana = NichirinKatana.make(Reg.data(p).forms > 0 ? BladeSpec.WATER_BLUE : BladeSpec.UNDYED, Math.min(100, score));
                if (!p.addItem(katana)) p.drop(katana, false);
                sound(Reg.KATANA_DRAW.get(), 1f, 1f);
                go(Step.INGOTS);
                Path.katanaMade((ServerPlayer) p);
                return true;
            }
            default -> { return true; }
        }
    }

    private void blow(ServerPlayer p) {
        float age = age(0) - Math.min(6, p.connection.latency() / 100f);      // judged as the smith saw it
        if (age(0) < 7) return;
        float miss = Math.abs(marker(Math.max(0, age)) - zone());
        lastGrade = miss <= PERFECT ? 2 : miss <= GOOD ? 1 : 0;
        score += lastGrade == 2 ? 20 : lastGrade == 1 ? 14 : 4;
        blows++;
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        sound(lastGrade == 2 ? Reg.FORGE_PERFECT.get() : Reg.FORGE_STRIKE.get(), 1f, lastGrade == 0 ? 0.75f : 0.95f + blows * 0.03f);
        ServerLevel l = (ServerLevel) level;
        double x = worldPosition.getX() + 0.5, y = worldPosition.getY() + 1.0, z = worldPosition.getZ() + 0.5;
        l.sendParticles(ParticleTypes.LAVA, x, y, z, 1 + lastGrade * 2, 0.12, 0.02, 0.12, 0);
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 5 + lastGrade * 9, 0.15, 0.03, 0.15, 0.25);
        if (blows >= BLOWS) {
            sound(Reg.FORGE_QUENCH.get(), 1f, 1f);
            go(Step.QUENCH);
        } else {
            since = level.getGameTime();
            sync();
        }
    }

    static void tick(Level l, BlockPos pos, BlockState s, ForgeBlockEntity f) {
        if (!(l instanceof ServerLevel sl)) return;
        long age = l.getGameTime() - f.since;
        switch (f.step) {
            case HEAT -> { if (age >= HEAT_TICKS) f.go(Step.HAMMER); }
            case HAMMER -> { if (age >= COOLS_AFTER) f.go(Step.HEAT); }              // went cold: heated again, nothing lost
            case QUENCH -> {
                if (age % 2 == 0) sl.sendParticles(ParticleTypes.CLOUD, pos.getX() + .5, pos.getY() + 1.05, pos.getZ() + .5, 2, .25, .04, .25, .015);
                if (age >= QUENCH_TICKS) f.go(Step.WRAP);
            }
            default -> { }
        }
    }

    private void hint(Player p, String key, int n) { p.displayClientMessage(Component.translatable(key, n), true); }

    private void sound(SoundEvent s, float v, float pitch) { level.playSound(null, worldPosition, s, SoundSource.BLOCKS, v, pitch); }

    void drop() {
        int n = step == Step.INGOTS ? ingots : INGOTS;
        if (n > 0) Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), new ItemStack(Reg.SCARLET_INGOT.get(), n));
    }

    // ---------------------------------------------------------------- saving
    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.saveAdditional(t, r);
        t.putInt("step", step.ordinal());
        t.putInt("ingots", ingots);
        t.putInt("blows", blows);
        t.putInt("score", score);
        t.putInt("grade", lastGrade);
        t.putLong("since", since);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
        super.loadAdditional(t, r);
        step = Step.values()[Math.floorMod(t.getInt("step"), Step.values().length)];
        ingots = t.getInt("ingots");
        blows = t.getInt("blows");
        score = t.getInt("score");
        lastGrade = t.getInt("grade");
        since = t.getLong("since");
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
