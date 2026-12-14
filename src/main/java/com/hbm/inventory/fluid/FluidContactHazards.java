package com.hbm.inventory.fluid;

import com.hbm.inventory.fluid.trait.FT_Corrosive;
import com.hbm.lib.ModDamageSource;
import net.minecraft.util.DamageSource;

/** Shared damage ratings for direct exposure to an RTM fluid. */
public final class FluidContactHazards {
    public static final DamageSource BOILING = new DamageSource(ModDamageSource.s_boil);

    private FluidContactHazards() { }

    public static float scalding(int temperature) {
        return temperature >= 100 ? 0.2F + (temperature - 100) * 0.02F : 0;
    }

    public static boolean ignites(int temperature) { return temperature >= 500; }

    public static float corrosion(FT_Corrosive trait) {
        return trait == null ? 0 : trait.getRating() / 60F;
    }
}
