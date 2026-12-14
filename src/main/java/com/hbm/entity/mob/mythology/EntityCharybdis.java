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

    public EntityCharybdis(World world) {
        super(world);
        setSize(7.2F, 4.15F);
        experienceValue = 110;
        specialCooldown = 110 + rand.nextInt(100);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(VORTEX_RADIUS, 0F);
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
        return super.getCanSpawnHere() && MythologySpawning.deepOcean(worldObj, x, z)
            && surface - posY >= height + 1 && surface - posY <= 15 && water(x, surface - 22, z);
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
                    playSound(voice() + ".hurt", 1.6F, 0.72F);
                } else if (state == FEEDING && age >= 24) {
                    begin(ACTIVE);
                }
            }
            return;
        }
        if (settings().specialAbilities && specialCooldown == 0 && isInWater()
                && worldObj.getClosestVulnerablePlayerToEntity(this, 48) != null) {
            dataWatcher.updateObject(VORTEX_RADIUS, MythologyConfig.whirlpoolRange);
            dataWatcher.updateObject(VORTEX_SURFACE, (float) surfaceY() - 0.15F);
            remaining = MythologyConfig.whirlpoolDuration;
            specialCooldown = remaining + settings().cooldown;
            begin(ACTIVE);
            playSound(voice() + ".ability", 1.8F, 0.93F);
        }
    }

    private boolean pull() {
        double radius = vortexRadius();
        double mouth = mouthY();
        AxisAlignedBB bounds = AxisAlignedBB.getBoundingBox(posX - radius, mouth - radius, posZ - radius,
            posX + radius, mouth + radius, posZ + radius);
        boolean feeding = false;
        for (Object entry : worldObj.getEntitiesWithinAABBExcludingEntity(this, bounds)) {
            Entity victim = (Entity) entry;
            boolean vehicle = boat(victim);
            if (!MythicCombat.prey(victim) || victim instanceof EntityCharybdis || victim.ridingEntity != null) continue;
            if (!vehicle && !(victim.isInWater() && (victim instanceof EntityLivingBase || victim instanceof EntityItem))) continue;
            double dx = posX - victim.posX;
            double dy = mouth - (victim.boundingBox.minY + victim.height * 0.5);
            double dz = posZ - victim.posZ;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance >= radius || !MythicCombat.loadedLine(this, victim)) continue;

            double closeness = 1 - distance / radius;
            double strength = MythologyConfig.whirlpoolStrength * (0.22 + 2.65 * closeness * closeness);
            double horizontal = Math.max(0.35, Math.sqrt(dx * dx + dz * dz));
            double tangent = Math.min(0.52, horizontal / 3);
            double vx = (dx - dz * tangent) / horizontal * strength;
            double vz = (dz + dx * tangent) / horizontal * strength;
            victim.motionX = MathHelper.clamp_double(victim.motionX + vx, -0.8, 0.8);
            victim.motionZ = MathHelper.clamp_double(victim.motionZ + vz, -0.8, 0.8);
            if (!vehicle) victim.motionY = MathHelper.clamp_double(victim.motionY + dy / Math.max(0.35, distance) * strength * 0.85, -0.6, 0.6);
            victim.velocityChanged = true;

            // Floating boats remain at the waterline until the vortex breaks them.
            boolean atMouth = distance < 2.6 || (vehicle && horizontal < 2.2 && Math.abs(victim.posY - vortexSurface()) < 2);
            if (atMouth && MythicCombat.visible(this, victim)) {
                if (victim instanceof EntityItem) {
                    victim.setDead();
                    feeding = true;
                } else if (MythicCombat.hit(this, victim, settings().damage * (distance < 1.3 ? 1.55F : 1F))) {
                    feeding = true;
                }
            }
        }
        return feeding;
    }

    public double mouthY() {
        return posY + height * 0.87;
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
        if (!worldObj.isRemote || !isEntityAlive() || (state != ACTIVE && state != FEEDING)) return;
        double vertical = vortexSurface() - mouthY();
        double radius = vortexRadius();
        for (int i = 0; i < 10; i++) {
            double progress = (getMythicAction().age() * 0.042 + i * 0.397) % 1;
            double dy = Math.max(0, Math.min(vertical, radius * 0.8)) * progress;
            double ring = Math.sqrt(Math.max(0, radius * radius - dy * dy)) * (0.09 + 0.83 * progress);
            double angle = ticksExisted * 0.15 + progress * 12 + i * 2.39996;
            double x = posX + Math.cos(angle) * ring;
            double z = posZ + Math.sin(angle) * ring;
            int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z);
            if (!worldObj.getChunkProvider().chunkExists(bx >> 4, bz >> 4)) continue;
            double y = mouthY() + dy;
            if (water(bx, MathHelper.floor_double(y), bz)) {
                worldObj.spawnParticle("bubble", x, y, z, -Math.sin(angle) * 0.16, 0.04, Math.cos(angle) * 0.16);
            }
            double surfaceRadius = Math.sqrt(Math.max(0, radius * radius - vertical * vertical));
            if (vertical >= 0 && surfaceRadius > 1 && i < 4) {
                double sx = posX + Math.cos(angle) * surfaceRadius * (0.3 + progress * 0.65);
                double sz = posZ + Math.sin(angle) * surfaceRadius * (0.3 + progress * 0.65);
                int fx = MathHelper.floor_double(sx), fz = MathHelper.floor_double(sz);
                if (worldObj.getChunkProvider().chunkExists(fx >> 4, fz >> 4)
                        && water(fx, MathHelper.floor_double(vortexSurface()), fz)) {
                    worldObj.spawnParticle("splash", sx, vortexSurface() + 0.22, sz, -Math.sin(angle) * 0.23, 0, Math.cos(angle) * 0.23);
                }
            }
        }
    }

    @Override
    protected void dropFewItems(boolean playerKill, int looting) {
        dropItem(MythologyItems.charybdisPearl, 1 + (rand.nextInt(4) < looting ? 1 : 0));
    }
}
