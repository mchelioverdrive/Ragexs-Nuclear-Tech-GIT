package com.hbm.entity.mob.clover;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/** Tracked contact region; the parent is its only health and persistence owner. */
public final class EntityCloverPart extends Entity {
    private EntityClover owner;

    public EntityCloverPart(World world) {
        super(world);
        noClip = true;
        isImmuneToFire = true;
        setSize(1F,1F);
    }

    @Override protected void entityInit() {
        dataWatcher.addObject(20,0);
        dataWatcher.addObject(21,0);
    }

    void attach(EntityClover parent, int region) {
        owner = parent;
        dataWatcher.updateObject(20,parent.getEntityId());
        dataWatcher.updateObject(21,region);
        follow();
    }

    public EntityClover owner() {
        if(owner == null || owner.isDead) {
            Entity candidate = worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(20));
            owner = candidate instanceof EntityClover ? (EntityClover)candidate : null;
        }
        return owner;
    }

    void follow() {
        EntityClover parent = owner();
        if(parent == null) return;
        AxisAlignedBB box = parent.regionBox(dataWatcher.getWatchableObjectInt(21));
        setPosition((box.minX+box.maxX)*0.5D,box.minY,(box.minZ+box.maxZ)*0.5D);
        boundingBox.setBounds(box.minX,box.minY,box.minZ,box.maxX,box.maxY,box.maxZ);
    }

    @Override public void onUpdate() {
        super.onUpdate();
        EntityClover parent = owner();
        if(parent == null || parent.isDead || parent.worldObj != worldObj) {
            if(!worldObj.isRemote || ticksExisted > 100) setDead();
            return;
        }
        if(worldObj.isRemote) follow();
    }

    @Override public boolean canBeCollidedWith() { return owner() != null && !owner().isPermanentlyDying(); }
    @Override public boolean canBePushed() { return false; }
    @Override public AxisAlignedBB getBoundingBox() { return canBeCollidedWith() ? boundingBox : null; }
    @Override public boolean attackEntityFrom(DamageSource source,float damage) {
        return owner() != null && owner().hit(EntityClover.regionForPart(dataWatcher.getWatchableObjectInt(21)),source,damage);
    }
    @Override public boolean isEntityEqual(Entity entity) { return entity == this || entity == owner(); }
    @Override public boolean writeToNBTOptional(NBTTagCompound n) { return false; }
    @Override protected void writeEntityToNBT(NBTTagCompound n) { }
    @Override protected void readEntityFromNBT(NBTTagCompound n) { setDead(); }
}
