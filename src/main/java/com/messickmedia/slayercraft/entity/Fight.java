package com.messickmedia.slayercraft.entity;

import net.minecraft.world.entity.ai.goal.Goal;

/** A demon's fighting mind. */
abstract class Fight extends Goal {
    /** Name of the attack in progress, or empty. */
    abstract String move();
    abstract boolean busy();
    /** Claws are committed: a blade can clash with them now. */
    abstract boolean striking();
    abstract void cancel();
}
