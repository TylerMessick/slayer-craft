package com.messickmedia.slayercraft.breath;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.messickmedia.slayercraft.breath.Arch.*;

/** Every form of every breathing style. Order inside a style is the unlock order. */
public final class Forms {
    private static final Map<Style, List<Form>> TABLE = new EnumMap<>(Style.class);

    private static Form f(String ord, String name, Arch arch, float a, float b, float dmg, int cost, int cd) {
        return new Form(ord, name, arch, a, b, dmg, cost, cd, -1, null);
    }

    static {
        TABLE.put(Style.WATER, List.of(
                f("First Form", "Water Surface Slash", SWEEP, 3.5f, 110, 1.5f, 12, 14),
                f("Second Form", "Water Wheel", RISING, 3.5f, 0, 1.7f, 15, 20),
                f("Third Form", "Flowing Dance", MULTI, 4, 3.2f, 0.8f, 18, 22),
                f("Fourth Form", "Striking Tide", MULTI, 3, 3.6f, 1.2f, 18, 24),
                f("Fifth Form", "Blessed Rain After the Drought", THRUST, 4.5f, 0, 3.0f, 20, 30),
                f("Sixth Form", "Whirlpool", SPIN, 4.5f, 2, 1.4f, 20, 28),
                f("Seventh Form", "Drop Ripple Thrust", THRUST, 6.5f, 0, 2.2f, 14, 16),
                f("Eighth Form", "Waterfall Basin", SLAM, 4, 0, 2.4f, 24, 34),
                f("Ninth Form", "Splashing Water Flow, Turbulent", DASH, 10, 0, 1.4f, 22, 28),
                f("Tenth Form", "Constant Flux", MULTI, 7, 3.6f, 1.0f, 30, 40).needs("flux"),
                f("Eleventh Form", "Dead Calm", COUNTER, 100, 5, 2.5f, 40, 120).rank(10).needs("tc_constant")));

        TABLE.put(Style.FLAME, List.of(
                f("First Form", "Unknowing Fire", DASH, 9, 0, 1.8f, 14, 18),
                f("Second Form", "Rising Scorching Sun", RISING, 3.5f, 0, 1.8f, 16, 20),
                f("Third Form", "Blazing Universe", SLAM, 3.5f, 0, 2.2f, 20, 26),
                f("Fourth Form", "Blooming Flame Undulation", SPIN, 4, 1, 1.6f, 18, 22),
                f("Fifth Form", "Flame Tiger", WAVE, 1, 0.9f, 2.8f, 28, 36),
                f("Ninth Form", "Rengoku", DASH, 14, 0, 3.5f, 45, 80).rank(10)));

        TABLE.put(Style.THUNDER, List.of(
                f("First Form", "Thunderclap and Flash", DASH, 10, 1, 2.2f, 14, 16),
                f("First Form", "Thunderclap and Flash: Sixfold", CHAIN, 6, 12, 1.6f, 26, 30),
                f("First Form", "Thunderclap and Flash: Godspeed", CHAIN, 8, 16, 2.0f, 34, 44),
                f("Second Form", "Rice Spirit", SPIN, 4, 3, 1.2f, 18, 22),
                f("Third Form", "Thunder Swarm", STORM, 6, 10, 1.1f, 22, 28),
                f("Fourth Form", "Distant Thunder", WAVE, 3, 1.4f, 1.4f, 18, 24),
                f("Fifth Form", "Heat Lightning", MULTI, 4, 3.6f, 1.2f, 20, 24),
                f("Sixth Form", "Rumble and Flash", SLAM, 4, 0, 2.4f, 24, 30),
                f("Seventh Form", "Flaming Thunder God", DASH, 18, 1, 4.0f, 45, 100).rank(10)));

        TABLE.put(Style.WIND, List.of(
                f("First Form", "Dust Whirlwind Cutter", DASH, 9, 0, 1.6f, 14, 18),
                f("Second Form", "Claws-Purifying Wind", MULTI, 4, 3.6f, 1.0f, 16, 20),
                f("Third Form", "Clean Storm Wind Tree", SPIN, 5, 1, 1.5f, 18, 22),
                f("Fourth Form", "Rising Dust Storm", RISING, 4.5f, 0, 1.7f, 18, 22),
                f("Fifth Form", "Cold Mountain Wind", STORM, 5, 8, 1.2f, 22, 28),
                f("Sixth Form", "Black Wind Mountain Mist", WAVE, 3, 0, 1.6f, 22, 28),
                f("Seventh Form", "Gale, Sudden Gusts", SWEEP, 5, 150, 1.8f, 20, 24),
                f("Eighth Form", "Primary Gale Slash", THRUST, 7, 0, 2.6f, 24, 30),
                f("Ninth Form", "Idaten Typhoon", SLAM, 6, 0, 3.0f, 40, 70)));

        TABLE.put(Style.STONE, List.of(
                f("First Form", "Serpentinite Bipolar", WAVE, 2, 0.8f, 2.0f, 18, 24),
                f("Second Form", "Upper Smash", SLAM, 3.5f, 0, 2.6f, 22, 30),
                f("Third Form", "Stone Skin", AURA, 0, 0, 0, 25, 200),
                f("Fourth Form", "Volcanic Rock, Rapid Conquest", STORM, 5, 12, 1.2f, 30, 36),
                f("Fifth Form", "Arcs of Justice", SWEEP, 6, 220, 3.0f, 40, 60)));

        TABLE.put(Style.MIST, List.of(
                f("First Form", "Low Clouds, Distant Haze", DASH, 8, 0, 1.6f, 14, 18),
                f("Second Form", "Eight-Layered Mist", MULTI, 8, 3.0f, 0.7f, 22, 26),
                f("Third Form", "Scattering Mist Splash", SPIN, 4.5f, 1, 1.5f, 18, 22),
                f("Fourth Form", "Shifting Flow Slash", SWEEP, 4, 100, 2.0f, 18, 20),
                f("Fifth Form", "Sea of Clouds and Haze", STORM, 6, 10, 1.1f, 24, 30),
                f("Sixth Form", "Lunar Dispersing Mist", RISING, 4, 0, 1.8f, 20, 24),
                f("Seventh Form", "Obscuring Clouds", AURA, 1, 0, 0, 30, 240)));

        TABLE.put(Style.SERPENT, List.of(
                f("First Form", "Winding Serpent Slash", SWEEP, 4, 160, 1.6f, 14, 16),
                f("Second Form", "Venom Fangs of the Narrow Head", THRUST, 6, 0, 2.2f, 16, 20),
                f("Third Form", "Coil Choke", SPIN, 3.5f, 1, 1.8f, 20, 24),
                f("Fourth Form", "Twin-Headed Reptile", MULTI, 2, 4, 1.8f, 20, 24),
                f("Fifth Form", "Slithering Serpent", CHAIN, 4, 10, 2.0f, 28, 34)));

        TABLE.put(Style.FLOWER, List.of(
                f("Second Form", "Honorable Shadow Plum", SPIN, 3.5f, 1, 1.6f, 14, 18),
                f("Fourth Form", "Crimson Hanagoromo", SWEEP, 4, 130, 1.8f, 16, 20),
                f("Fifth Form", "Peonies of Futility", MULTI, 9, 3, 0.6f, 22, 26),
                f("Sixth Form", "Whirling Peach", RISING, 3.5f, 0, 1.8f, 18, 22),
                f("Final Form", "Equinoctial Vermilion Eye", AURA, 4, 0, 0, 40, 600).rank(10)));

        TABLE.put(Style.INSECT, List.of(
                f("Butterfly Dance", "Caprice", THRUST, 5, 0, 1.0f, 12, 14),
                f("Dance of the Bee Sting", "True Flutter", DASH, 7, 1, 1.2f, 14, 16),
                f("Dance of the Dragonfly", "Compound Eye Hexagon", MULTI, 6, 3, 0.6f, 20, 24),
                f("Dance of the Centipede", "Hundred-Legged Zigzag", CHAIN, 6, 10, 0.9f, 26, 30)));

        TABLE.put(Style.LOVE, List.of(
                f("First Form", "Shivers of First Love", DASH, 9, 0, 1.6f, 14, 18),
                f("Second Form", "Love Pangs", MULTI, 5, 3.6f, 1.0f, 18, 22),
                f("Third Form", "Catlove Shower", STORM, 5, 10, 1.0f, 22, 26),
                f("Fifth Form", "Swaying Love, Wildclaw", SPIN, 4.5f, 1, 1.6f, 20, 24),
                f("Sixth Form", "Cat-Legged Winds of Love", RISING, 4, 0, 1.8f, 22, 26)));

        TABLE.put(Style.SOUND, List.of(
                f("First Form", "Roar", SLAM, 4, 0, 2.4f, 20, 26),
                f("Fourth Form", "Constant Resounding Slashes", SPIN, 4, 3, 1.3f, 26, 32),
                f("Fifth Form", "String Performance", STORM, 6, 12, 1.2f, 32, 40)));

        TABLE.put(Style.BEAST, List.of(
                f("First Fang", "Pierce", THRUST, 5, 0, 2.0f, 12, 14),
                f("Second Fang", "Slice", SWEEP, 3.5f, 120, 1.6f, 12, 14),
                f("Third Fang", "Devour", MULTI, 2, 3, 1.8f, 16, 18),
                f("Fourth Fang", "Slice 'n' Dice", STORM, 4, 8, 1.1f, 20, 24),
                f("Fifth Fang", "Crazy Cutting", SPIN, 4, 3, 1.2f, 22, 26),
                f("Sixth Fang", "Palisade Bite", SWEEP, 3, 60, 2.6f, 18, 22),
                f("Seventh Form", "Spatial Awareness", AURA, 2, 0, 0, 15, 200),
                f("Eighth Fang", "Explosive Rush", DASH, 12, 0, 2.4f, 26, 30),
                f("Ninth Fang", "Extending Bendy Slash", THRUST, 8, 0, 2.0f, 22, 24),
                f("Tenth Fang", "Whirling Fangs", SPIN, 5, 4, 1.4f, 32, 40)));

        TABLE.put(Style.SUN, List.of(
                f("Dance", "Dance", SWEEP, 4, 140, 2.0f, 14, 16),
                f("Second Dance", "Clear Blue Sky", SPIN, 4.5f, 1, 2.0f, 18, 20),
                f("Third Dance", "Raging Sun", MULTI, 2, 4, 2.0f, 18, 22),
                f("Fourth Dance", "Burning Bones, Summer Sun", SWEEP, 5, 180, 2.2f, 22, 24),
                f("Fifth Dance", "Setting Sun Transformation", RISING, 4, 0, 2.2f, 22, 24),
                f("Sixth Dance", "Solar Heat Haze", DASH, 10, 0, 2.2f, 22, 26),
                f("Seventh Dance", "Beneficent Radiance", SLAM, 4.5f, 0, 2.6f, 26, 30),
                f("Eighth Dance", "Sunflower Thrust", THRUST, 7, 0, 3.0f, 24, 28),
                f("Ninth Dance", "Dragon Sun Halo Head Dance", CHAIN, 6, 12, 2.2f, 32, 36),
                f("Tenth Dance", "Fire Wheel", RISING, 4.5f, 0, 2.4f, 26, 30),
                f("Eleventh Dance", "Fake Rainbow", AURA, 5, 0, 0, 25, 160),
                f("Twelfth Dance", "Flame Dance", MULTI, 4, 4, 1.6f, 28, 32),
                f("Thirteenth Form", "The Twelve Dances, Unbroken", MULTI, 12, 5, 2.0f, 60, 200).rank(10).needs("sun13")));

        TABLE.put(Style.MOON, List.of(
                f("First Form", "Dark Moon, Evening Palace", SWEEP, 4, 150, 1.8f, 16, 18),
                f("Second Form", "Pearl Flower Moongazing", WAVE, 3, 0, 1.6f, 18, 22),
                f("Third Form", "Loathsome Moon, Chains", WAVE, 5, 0, 1.4f, 22, 26),
                f("Fifth Form", "Moon Spirit Calamitous Eddy", SPIN, 5, 2, 1.5f, 24, 28),
                f("Sixth Form", "Perpetual Night, Lonely Moon - Incessant", STORM, 7, 14, 1.2f, 30, 34),
                f("Seventh Form", "Mirror of Misfortune, Moonlit", WAVE, 7, 0, 1.4f, 30, 34),
                f("Eighth Form", "Moon-Dragon Ringtail", THRUST, 10, 0, 2.4f, 30, 34),
                f("Ninth Form", "Waning Moonswaths", MULTI, 6, 4, 1.2f, 32, 36),
                f("Tenth Form", "Drilling Slashes, Moon Through Bamboo Leaves", SPIN, 6, 3, 1.3f, 36, 40),
                f("Fourteenth Form", "Catastrophe, Tenman Crescent Moon", STORM, 10, 20, 1.5f, 46, 60),
                f("Sixteenth Form", "Moonbow, Half Moon", WAVE, 9, 0.9f, 2.4f, 60, 90).rank(10)));
    }

    public static List<Form> of(Style s) {
        return TABLE.get(s);
    }

    public static int total() {
        int n = 0;
        for (List<Form> l : TABLE.values()) n += l.size();
        return n;
    }

    private Forms() {}
}
