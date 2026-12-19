package com.hbm.entity.mob.alien;

import com.hbm.dim.trait.CBT_Atmosphere;
import com.hbm.handler.atmosphere.ChunkAtmosphereManager;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

public abstract class EntityAlien extends EntityCreature {
    protected EntityAlien(World world) {
        super(world);
        getNavigator().setAvoidsWater(true);
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 8F));
        tasks.addTask(7, new EntityAILookIdle(this));
    }

    abstract AlienSpawning.Habitat habitat();

    public final boolean isAdaptedTo(CBT_Atmosphere atmosphere) {
        return habitat().supports(atmosphere);
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    public final boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY);
        int z = MathHelper.floor_double(posZ);
        return !worldObj.isRemote && y > 0 && y < worldObj.getHeight() - 1
            && worldObj.checkChunksExist(x - 2, 0, z - 2, x + 2, worldObj.getHeight() - 1, z + 2)
            && habitat().permits(worldObj, x, z)
            && World.doesBlockHaveSolidTopSurface(worldObj, x, y - 1, z)
            && isAdaptedTo(ChunkAtmosphereManager.proxy.getAtmosphere(this))
            && worldObj.checkNoEntityCollision(boundingBox)
            && worldObj.getCollidingBoundingBoxes(this, boundingBox).isEmpty()
            && !worldObj.isAnyLiquid(boundingBox);
    }

    protected final boolean strike(Entity target, float damage) {
        return target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
    }

    public static final class PrismGrazer extends EntityAlien {
        public PrismGrazer(World world) {
            super(world);
            setSize(0.85F, 0.95F);
            tasks.addTask(1, new EntityAIAvoidEntity(this, EntityPlayer.class, 7F, 1.15D, 1.6D));
            tasks.addTask(5, new EntityAIWander(this, 0.8D));
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(14D);
            getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.26D);
        }

        @Override
        AlienSpawning.Habitat habitat() {
            return AlienSpawning.Habitat.LAYTHE;
        }
    }

    public static final class Rillback extends EntityAlien {
        private static final String HOME_TAG = "RillbackHome";
        private static final int TERRITORY_RADIUS = 12;

        public Rillback(World world) {
            super(world);
            setSize(1.1F, 0.85F);
            tasks.addTask(1, new EntityAIAttackOnCollide(this, EntityPlayer.class, 1.2D, false));
            tasks.addTask(3, new EntityAIMoveTowardsRestriction(this, 1.0D));
            tasks.addTask(5, new EntityAIWander(this, 0.7D));
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(26D);
            getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.23D);
            getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.45D);
        }

        @Override
        AlienSpawning.Habitat habitat() {
            return AlienSpawning.Habitat.DUNA;
        }

        @Override
        protected void updateAITick() {
            super.updateAITick();
            if (!hasHome()) {
                setHomeArea(MathHelper.floor_double(posX), MathHelper.floor_double(posY),
                    MathHelper.floor_double(posZ), TERRITORY_RADIUS);
            }
            ChunkCoordinates home = getHomePosition();
            EntityLivingBase target = getAttackTarget();
            if (target != null && (!(target instanceof EntityPlayer) || !target.isEntityAlive()
                    || worldObj.difficultySetting == EnumDifficulty.PEACEFUL
                    || ((EntityPlayer) target).capabilities.disableDamage
                    || target.getDistanceSq(home.posX + 0.5D, home.posY, home.posZ + 0.5D) >= TERRITORY_RADIUS * TERRITORY_RADIUS
                    || !isWithinHomeDistanceCurrentPosition())) {
                setAttackTarget(null);
                getNavigator().clearPathEntity();
            }
            if (target == null && ticksExisted % 10 == 0 && isWithinHomeDistanceCurrentPosition()
                    && worldObj.difficultySetting != EnumDifficulty.PEACEFUL) {
                EntityPlayer intruder = worldObj.getClosestVulnerablePlayer(home.posX + 0.5D, home.posY, home.posZ + 0.5D, 7D);
                if (intruder != null && intruder.isEntityAlive() && getEntitySenses().canSee(intruder)) setAttackTarget(intruder);
            }
        }

        @Override
        public boolean attackEntityAsMob(Entity target) {
            if (!strike(target, 4F)) return false;
            float yaw = rotationYaw * (float) Math.PI / 180F;
            target.addVelocity(-MathHelper.sin(yaw) * 0.65D, 0.2D, MathHelper.cos(yaw) * 0.65D);
            return true;
        }

        @Override
        public void writeEntityToNBT(NBTTagCompound tag) {
            super.writeEntityToNBT(tag);
            if (hasHome()) {
                ChunkCoordinates home = getHomePosition();
                tag.setIntArray(HOME_TAG, new int[] {home.posX, home.posY, home.posZ});
            }
        }

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {
            super.readEntityFromNBT(tag);
            int[] home = tag.getIntArray(HOME_TAG);
            if (home.length == 3) setHomeArea(home[0], home[1], home[2], TERRITORY_RADIUS);
        }
    }

    public static final class CinderSkitter extends EntityAlien implements IMob {
        public CinderSkitter(World world) {
            super(world);
            setSize(1.15F, 0.65F);
            isImmuneToFire = true;
            experienceValue = 5;
            tasks.addTask(1, new EntityAIAttackOnCollide(this, EntityPlayer.class, 1.25D, true));
            tasks.addTask(5, new EntityAIWander(this, 0.9D));
            targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20D);
            getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.32D);
            getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(22D);
        }

        @Override
        AlienSpawning.Habitat habitat() {
            return AlienSpawning.Habitat.EVE;
        }

        @Override
        public void onLivingUpdate() {
            if (!worldObj.isRemote && worldObj.difficultySetting == EnumDifficulty.PEACEFUL) {
                setDead();
                return;
            }
            super.onLivingUpdate();
        }

        @Override
        public boolean attackEntityAsMob(Entity target) {
            if (!strike(target, 3F)) return false;
            target.setFire(2);
            return true;
        }
    }
}
