package com.hbm.entity.mob.mythology;

import com.hbm.config.MythologyConfig;
import com.hbm.config.MythologyConfig.Creature;
import com.hbm.items.MythologyItems;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public final class EntityCharybdis extends EntityMythicSeaMonster {
    public static final int ACTIVE = 1, FEEDING = 2, RECOVERING = 3;
    private static final int VORTEX_RADIUS = 25;
    private static final int VORTEX_SURFACE = 26;
    private int remaining;
    public static final float FUNNEL_DEPTH = 7.0F;
    public static final float MOUTH_RADIUS = 2.25F;

    public EntityCharybdis(World world) {
        super(world);
        setSize(5.2F, 3.2F);
        ignoreFrustumCheck = true;
        experienceValue = 110;
        specialCooldown = 110 + rand.nextInt(100);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(VORTEX_RADIUS, MythologyConfig.DEFAULT_WHIRLPOOL_RADIUS);
        dataWatcher.addObject(VORTEX_SURFACE, 0F);
    }

    @Override protected Creature settings() { return MythologyConfig.CHARYBDIS; }
    @Override protected String voice() { return "hbm:mythology.charybdis"; }
    @Override protected Item getDropItem() { return MythologyItems.charybdisPearl; }
    @Override public int getMaxSpawnedInChunk() { return 1; }

    @Override
    public boolean getCanSpawnHere() {
        int x = MathHelper.floor_double(posX);
        int z = MathHelper.floor_double(posZ);
        int surface = surfaceY();
        return super.getCanSpawnHere() && surface - posY >= 8 && surface - posY <= 12
            && MythologySpawning.oceanBasin(worldObj, x, surface, z, MathHelper.ceiling_float_int(MythologyConfig.whirlpoolRange) + 1, 22);
    }

    @Override
    public boolean isInRangeToRenderDist(double distanceSquared) {
        return distanceSquared < 152 * 152;
    }

    @Override
    protected void tickEncounter() {
        stopSwimming();
        int state = getMythicAction().current();
        int age = getMythicAction().age();
        if (state == RECOVERING) {
            if (age >= 45) begin(0);
            return;
        }
        if (state == ACTIVE || state == FEEDING) {
            if (--remaining <= 0 || !isInWater()) {
                begin(RECOVERING);
                specialCooldown = settings().cooldown;
                return;
            }
            if (age % 4 == 0) {
                boolean ate = pull();
                if (ate && state != FEEDING) {
                    begin(FEEDING);
                    playSound(voice() + ".hurt", 1.6F, .72F);
                } else if (state == FEEDING && age >= 24) {
                    begin(ACTIVE);
                }
            }
            return;
        }
        if (!isInWater()) return;
        if (ticksExisted % 16 == 0 || vortexSurface() <= 0) {
            int surface = surfaceY();
            dataWatcher.updateObject(VORTEX_SURFACE, surface > posY + 1 ? (float) surface - .09F : 0F);
            dataWatcher.updateObject(VORTEX_RADIUS, MythologyConfig.whirlpoolRange);
        }
        if (vortexSurface() <= 0) return;
        double anchorOffset = vortexSurface() - 9 - posY;
        if (Math.abs(anchorOffset) > .2 && canSwimAt(0, Math.signum(anchorOffset) * .5, 0, true)) {
            motionY = MathHelper.clamp_double(anchorOffset * .05, -.17, .17);
        }
        if (settings().specialAbilities && specialCooldown == 0 && Math.abs(anchorOffset) < 1.25
                && worldObj.getClosestVulnerablePlayerToEntity(this, 48) != null) {
            remaining = MythologyConfig.whirlpoolDuration;
            specialCooldown = remaining + settings().cooldown;
            begin(ACTIVE);
            playSound(voice() + ".ability", 1.8F, .93F);
        }
    }
    private boolean pull() {
        double radius = vortexRadius();
        double mouth = mouthY();
        AxisAlignedBB bounds = AxisAlignedBB.getBoundingBox(posX - radius, mouth - 2, posZ - radius,
            posX + radius, vortexSurface() + 1.6, posZ + radius);
        boolean feeding = false;
        for (Object entry : worldObj.getEntitiesWithinAABBExcludingEntity(this, bounds)) {
            Entity victim = (Entity) entry;
            boolean vehicle = boat(victim);
            if (!MythicCombat.prey(victim) || victim instanceof EntityMythicSeaMonster || victim.ridingEntity != null) continue;
            if (!vehicle && !(victim.isInWater() && (victim instanceof EntityLivingBase || victim instanceof EntityItem))) continue;
            double dx = posX - victim.posX;
            double dy = mouth - (victim.boundingBox.minY + victim.height * .5);
            double dz = posZ - victim.posZ;
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            if (horizontal >= radius || !MythicCombat.visible(this, victim)) continue;

            double closeness = 1 - horizontal / radius;
            double strength = MythologyConfig.whirlpoolStrength * closeness * (.75 + 1.65 * closeness);
            double divisor = Math.max(.35, horizontal);
            double tangent = Math.min(.78, horizontal / 2);
            double vx = (dx + dz * tangent) / divisor * strength;
            double vz = (dz - dx * tangent) / divisor * strength;
            victim.motionX = MathHelper.clamp_double(victim.motionX + vx, -.8, .8);
            victim.motionZ = MathHelper.clamp_double(victim.motionZ + vz, -.8, .8);
            if (!vehicle && dy < 0) victim.motionY = Math.max(-.55, victim.motionY - strength * closeness * .85);
            victim.velocityChanged = true;

            // Boats remain afloat until they reach the surface directly above the throat.
            boolean atMouth = horizontal < MOUTH_RADIUS * (radius / MythologyConfig.DEFAULT_WHIRLPOOL_RADIUS) && (vehicle || Math.abs(dy) < 2.3);
            if (atMouth) {
                if (victim instanceof EntityItem) {
                    victim.setDead();
                    feeding = true;
                } else if (MythicCombat.hit(this, victim, settings().damage * (horizontal < 1.3 && Math.abs(dy) < 1.8 ? 1.55F : 1F))) {
                    feeding = true;
                }
            }
        }
        return feeding;
    }

    public double mouthY() {
        return vortexSurface() - FUNNEL_DEPTH;
    }
    public float vortexRadius() {
        return dataWatcher.getWatchableObjectFloat(VORTEX_RADIUS);
    }

    public float vortexSurface() {
        return dataWatcher.getWatchableObjectFloat(VORTEX_SURFACE);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        int state = getMythicAction().current();
        if (!worldObj.isRemote || !isEntityAlive() || (state != ACTIVE && state != FEEDING) || ticksExisted % 3 != 0) return;
        net.minecraft.entity.player.EntityPlayer observer = worldObj.getClosestPlayer(posX, vortexSurface(), posZ, 48);
        if (observer == null) return;
        int count = getDistanceSqToEntity(observer) < 24 * 24 ? 9 : 3;
        double radius = vortexRadius();
        for (int i = 0; i < count; i++) {
            boolean rim = i % 3 == 0;
            double fraction = rim ? .87 + rand.nextDouble() * .13 : .20 + rand.nextDouble() * .69;
            double angle = rand.nextDouble() * Math.PI * 2;
            double cos = Math.cos(angle), sin = Math.sin(angle);
            double x = posX + cos * fraction * radius, z = posZ + sin * fraction * radius;
            int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z);
            if (!worldObj.getChunkProvider().chunkExists(bx >> 4, bz >> 4)
                    || !water(bx, MathHelper.floor_double(vortexSurface()), bz)) continue;
            double y = rim ? vortexSurface() + .16 : mouthY() + FUNNEL_DEPTH * Math.sqrt(fraction);
            worldObj.spawnParticle(rim ? "splash" : "bubble", x, y, z,
                -cos * .10 - sin * .16, rim ? .06 : -.08, -sin * .10 + cos * .16);
        }
    }
    @Override
    protected void dropFewItems(boolean playerKill, int looting) {
        dropItem(MythologyItems.charybdisPearl, 1 + (rand.nextInt(4) < looting ? 1 : 0));
    }
}
