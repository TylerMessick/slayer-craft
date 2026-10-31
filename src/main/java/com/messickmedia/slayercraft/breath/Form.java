package com.messickmedia.slayercraft.breath;

/**
 * One breathing form.
 * a / b are archetype parameters (see {@link Arch}); dmg multiplies the wielder's attack damage.
 * rank is the minimum Slayer rank (-1 = derived from the form's position in its style).
 * special is an extra requirement id handled by Progression ("tc_constant", "mark", "hashira", "sun13"...).
 */
public record Form(String ordinal, String name, Arch arch, float a, float b, float dmg, int cost, int cooldown,
                   int rank, String special) {

    public String fullName() {
        return ordinal + ": " + name;
    }

    public Form rank(int r) {
        return new Form(ordinal, name, arch, a, b, dmg, cost, cooldown, r, special);
    }

    public Form needs(String s) {
        return new Form(ordinal, name, arch, a, b, dmg, cost, cooldown, rank, s);
    }
}
