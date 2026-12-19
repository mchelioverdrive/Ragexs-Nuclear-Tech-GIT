package com.hbm.entity.mob.mythology;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/** Like Colossus parts, these contact regions are indexed by their own chunks and derive their pose from the parent. */
public final class EntityCetusPart extends Entity {
    private EntityCetus owner;

    public EntityCetusPart(World world) {
        super(world);
        noClip = true;
        setSize(1, 1);
    }

    @Override protected void entityInit() {
        dataWatcher.addObject(20, 0);
        dataWatcher.addObject(21, (byte) 0);
    }

    void attach(EntityCetus creature, int part) {
        owner = creature;
        dataWatcher.updateObject(20, creature.getEntityId());
        dataWatcher.updateObject(21, (byte) part);
        follow();
    }

    private EntityCetus owner() {
        if (owner == null || owner.isDead) {
            Entity entity = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(20));
            owner = entity instanceof EntityCetus ? (EntityCetus) entity : null;
        }
        return owner;
    }

    int slot() { return dataWatcher.getWatchableObjectByte(21); }

    void moveTo(double x, double y, double z) {
        float radius = CetusPose.partRadius(slot()), halfHeight = CetusPose.partHalfHeight(slot());
        setPosition(x, y, z);
        boundingBox.setBounds(x - radius, y - halfHeight, z - radius, x + radius, y + halfHeight, z + radius);
    }

    private void follow() {
        EntityCetus creature = owner();
        if (creature != null) creature.movePart(this);
    }

    @Override public void onUpdate() {
        super.onUpdate();
        EntityCetus creature = owner();
        if (creature != null && creature.isEntityAlive()) follow();
        else if (!worldObj.isRemote || ticksExisted > 80 || creature != null) setDead();
    }

    @Override public boolean canBeCollidedWith() { return owner() != null && owner().isEntityAlive(); }

    @Override public boolean attackEntityFrom(DamageSource source, float damage) {
        EntityCetus creature = owner();
        return !worldObj.isRemote && creature != null && source.getEntity() != creature
            && !(source.getEntity() instanceof EntityCetusPart) && creature.attackEntityFrom(source, damage);
    }

    @Override public boolean isEntityEqual(Entity other) { return other == this || other == owner(); }
    @Override public boolean writeToNBTOptional(NBTTagCompound tag) { return false; }
    @Override protected void writeEntityToNBT(NBTTagCompound tag) { }
    @Override protected void readEntityFromNBT(NBTTagCompound tag) { setDead(); }
}
