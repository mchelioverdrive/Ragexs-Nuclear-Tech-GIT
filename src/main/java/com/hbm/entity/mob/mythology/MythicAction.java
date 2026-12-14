package com.hbm.entity.mob.mythology;

import net.minecraft.entity.EntityLiving;

/** One watcher carries the action and its world tick for observers that start tracking mid-animation. */
public final class MythicAction {
    private static final int WATCHER = 24;
    private static final int CLOCK_MASK = 0xFFFFFF;
    private final EntityLiving entity;

    MythicAction(EntityLiving entity) {
        this.entity = entity;
    }

    static void init(EntityLiving entity) {
        entity.getDataWatcher().addObject(WATCHER, 0);
    }

    void start(int action) {
        entity.getDataWatcher().updateObject(WATCHER, (action << 24) | clock());
    }

    public int current() {
        return entity.getDataWatcher().getWatchableObjectInt(WATCHER) >>> 24;
    }

    public int age() {
        int elapsed = (clock() - (entity.getDataWatcher().getWatchableObjectInt(WATCHER) & CLOCK_MASK)) & CLOCK_MASK;
        return elapsed > CLOCK_MASK / 2 ? 0 : elapsed;
    }

    private int clock() {
        return (int) entity.worldObj.getTotalWorldTime() & CLOCK_MASK;
    }
}
