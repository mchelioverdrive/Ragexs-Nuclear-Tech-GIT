package com.hbm.world.underworld;

import net.minecraft.world.World;

public final class EntityPhlegyas extends EntityCharon {
    public EntityPhlegyas(World world) { super(world); }

    @Override protected String getLivingSound() { return "hbm:underworld.creature.phlegyas.idle"; }
}
