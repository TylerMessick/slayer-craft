package com.messickmedia.slayercraft.block;

import com.messickmedia.slayercraft.breath.Style;
import com.messickmedia.slayercraft.data.SlayerData;
import com.messickmedia.slayercraft.entity.demon.DemonLogic;
import com.messickmedia.slayercraft.event.Missions;
import com.messickmedia.slayercraft.item.BladeSpec;
import com.messickmedia.slayercraft.item.NichirinBladeItem;
import com.messickmedia.slayercraft.registry.ModAttachments;
import com.messickmedia.slayercraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/**
 * Runs the forging animation. Timeline (ticks):
 * 0-20 the ingots heat, 20-100 five hammer strikes shape the blade, 100-124 quench in steam,
 * 124-150 the blade takes on its breathing style's color, then it is handed over.
 */
public class ForgeBlockEntity extends BlockEntity {
    public static final int HEAT_END = 20, HAMMER_END = 100, QUENCH_END = 124, DONE = 150, STRIKE_EVERY = 16;

    private int progress = -1;
    private BladeSpec spec = BladeSpec.DEFAULT;
    private UUID owner;

    public ForgeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FORGE.get(), pos, state);
    }

    public boolean busy() {
        return progress >= 0;
    }

    public int progress() {
        return progress;
    }

    public BladeSpec spec() {
        return spec;
    }

    public void start(BladeSpec spec, UUID owner) {
        this.spec = spec;
        this.owner = owner;
        this.progress = 0;
        changed();
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1f, 1f);
        }
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ForgeBlockEntity be) {
        if (be.progress < 0) return;
        be.progress++;
        int t = be.progress;
        double x = pos.getX() + 0.5, y = pos.getY() + 1.05, z = pos.getZ() + 0.5;

        if (level.isClientSide) {
            if (t < HAMMER_END && level.random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.SMALL_FLAME, x + (level.random.nextDouble() - 0.5) * 0.4, y, z + (level.random.nextDouble() - 0.5) * 0.4, 0, 0.01, 0);
            }
            return;
        }
        ServerLevel sl = (ServerLevel) level;
        if (t <= HEAT_END && t % 5 == 0) {
            sl.sendParticles(ParticleTypes.LAVA, x, y, z, 2, 0.15, 0.05, 0.15, 0);
            level.playSound(null, pos, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.8f, 1.2f);
        } else if (t > HEAT_END && t < HAMMER_END && (t - HEAT_END) % STRIKE_EVERY == STRIKE_EVERY - 3) {
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7f, 0.9f + level.random.nextFloat() * 0.3f);
            sl.sendParticles(ParticleTypes.LAVA, x, y, z, 3, 0.1, 0.02, 0.1, 0);
            sl.sendParticles(ParticleTypes.FLAME, x, y, z, 8, 0.25, 0.05, 0.25, 0.04);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 0.1, z, 10, 0.3, 0.1, 0.3, 0.3);
        } else if (t == HAMMER_END) {
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1f, 0.8f);
            sl.sendParticles(ParticleTypes.CLOUD, x, y + 0.2, z, 40, 0.4, 0.2, 0.4, 0.05);
        } else if (t > HAMMER_END && t < QUENCH_END && t % 3 == 0) {
            sl.sendParticles(ParticleTypes.CLOUD, x, y + 0.3, z, 4, 0.3, 0.2, 0.3, 0.02);
        } else if (t >= QUENCH_END && t < DONE) {
            Style s = be.spec.styleEnum();
            double a = t * 0.5;
            double h = (t - QUENCH_END) / (double) (DONE - QUENCH_END);
            sl.sendParticles(DemonLogic.dust(s.color, 1.2f), x + Math.cos(a) * 0.6, y + 0.2 + h * 0.8, z + Math.sin(a) * 0.6, 1, 0, 0, 0, 0);
            sl.sendParticles(DemonLogic.dust(s.color, 1.2f), x - Math.cos(a) * 0.6, y + 0.2 + h * 0.8, z - Math.sin(a) * 0.6, 1, 0, 0, 0, 0);
            if (t == QUENCH_END) level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5f, 0.8f);
        }

        if (t >= DONE) be.finish(sl);
    }

    private void finish(ServerLevel level) {
        ItemStack blade = NichirinBladeItem.make(spec);
        Style s = spec.styleEnum();
        ServerPlayer p = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        if (p != null && p.level() == level && p.distanceToSqr(worldPosition.getCenter()) < 12 * 12) {
            if (!p.getInventory().add(blade)) p.drop(blade, false);
            p.sendSystemMessage(Component.literal("Your blade turned jet black. Its wrap is dyed " + colorWord(s) + " for " + s.title() + ".")
                    .withStyle(st -> st.withColor(TextColor.fromRgb(s.color))));
            SlayerData d = ModAttachments.get(p);
            if (!d.forged) {
                d.forged = true;
                d.markDirty();
                if (d.crow == null) Missions.assignCrow(p, d);
            }
        } else {
            ItemEntity e = new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, blade);
            level.addFreshEntity(e);
        }
        level.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.8f, 1.2f);
        progress = -1;
        owner = null;
        changed();
    }

    static String colorWord(Style s) {
        return switch (s) {
            case WATER -> "deep blue";
            case FLAME -> "flame red";
            case THUNDER -> "thunder yellow";
            case WIND -> "wind green";
            case STONE -> "stone grey";
            case MIST -> "mist white";
            case SERPENT -> "serpent violet";
            case FLOWER -> "blossom pink";
            case INSECT -> "wisteria purple";
            case LOVE -> "love pink";
            case SOUND -> "golden";
            case BEAST -> "jagged grey";
            case SUN -> "sunrise orange";
            case MOON -> "moonlit purple";
        };
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("progress", progress);
        tag.putInt("style", spec.style());
        tag.putInt("guard", spec.guard());
        tag.putInt("wrap", spec.wrap());
        if (owner != null) tag.putUUID("owner", owner);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        progress = tag.contains("progress") ? tag.getInt("progress") : -1;
        spec = new BladeSpec(tag.getInt("style"), tag.getInt("guard"), tag.getInt("wrap"));
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
