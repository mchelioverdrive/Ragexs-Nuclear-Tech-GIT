package com.hbm.entity.mob.mythology;

import com.hbm.config.MythologyConfig;
import com.hbm.config.MythologyConfig.Creature;
import com.hbm.items.MythologyItems;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public final class EntityCetus extends EntityMythicSeaMonster {
    public static final int BITE = 1, LUNGE = 2, SWEEP = 3, BREACH = 4, DIVE = 5;
    private Entity prey;
    private int scanDelay;
    private int attackDelay;
    private int nextSurface;
    private int roamDelay;
    private double goalX, goalY, goalZ;
    private int strikes;
    private boolean breachStrike;

    public EntityCetus(World world) {
        super(world);
        setSize(5.3F, 3.3F);
        experienceValue = 95;
        nextSurface = 220 + rand.nextInt(180);
    }

    @Override protected Creature settings() { return MythologyConfig.CETUS; }
    @Override protected String voice() { return "hbm:mythology.cetus"; }
    @Override protected Item getDropItem() { return MythologyItems.cetusTooth; }
    @Override public int getMaxSpawnedInChunk() { return 1; }

    @Override
    public boolean getCanSpawnHere() {
        int surface = surfaceY();
        return super.getCanSpawnHere() && surface >= posY + height && surface - posY < 24
            && water(MathHelper.floor_double(posX), surface - 8, MathHelper.floor_double(posZ))
            && MythologySpawning.cetusHabitat(worldObj, MathHelper.floor_double(posX), MathHelper.floor_double(posZ));
    }

    @Override
    protected void tickEncounter() {
        if (nextSurface > 0) nextSurface--;
        if (attackDelay > 0) attackDelay--;
        if (prey != null && (!isPrey(prey) || getDistanceSqToEntity(prey) > 42 * 42)) prey = null;
        if (--scanDelay <= 0) {
            scanDelay = 22 + rand.nextInt(9);
            scanForPrey();
        }

        int action = getMythicAction().current();
        int age = getMythicAction().age();
        if (action == BREACH) {
            breach(age);
        } else if (action == DIVE) {
            swimTowards(posX + forwardX() * 3, goalY, posZ + forwardZ() * 3, 0.35, true);
            if (age >= 37 || posY < goalY + 0.4) endAttack(10);
        } else if (action != 0) {
            attack(action, age);
        } else if (prey != null && engage()) {
            return;
        } else if (nextSurface == 0 && startBreach(false)) {
            return;
        } else if (prey != null) {
            double swimY = Math.min(prey.posY + prey.height * 0.25, surfaceY() - height + 0.75);
            swimTowards(prey.posX, swimY, prey.posZ, 0.38, true);
        } else {
            roam();
        }
    }

    private boolean isPrey(Entity entity) {
        if (!MythicCombat.prey(entity)) return false;
        if (boat(entity)) return entity.riddenByEntity instanceof EntityLivingBase && MythicCombat.prey(entity.riddenByEntity);
        return entity instanceof EntityLivingBase && !(entity instanceof EntityMythicSeaMonster)
            && entity.ridingEntity == null && entity.isInWater();
    }

    private void scanForPrey() {
        double best = prey == null ? 36 * 36 : getDistanceSqToEntity(prey);
        for (Object entry : worldObj.getEntitiesWithinAABBExcludingEntity(this, boundingBox.expand(36, 19, 36))) {
            Entity candidate = (Entity) entry;
            double distance = getDistanceSqToEntity(candidate);
            if (distance < best && isPrey(candidate) && MythicCombat.loadedLine(this, candidate)) {
                prey = candidate;
                best = distance;
            }
        }
    }

    private boolean engage() {
        if (attackDelay > 0) return false;
        double distance = MythicCombat.distanceToBody(this, prey);
        if (settings().specialAbilities && specialCooldown == 0 && distance <= 9 * 9) {
            if (prey.posY > posY + height * 0.65 && startBreach(true)) return true;
            if (!MythicCombat.visible(this, prey)) return false;
            specialCooldown = settings().cooldown;
            begin(distance > 4.8 * 4.8 ? LUNGE : SWEEP);
        } else if (distance <= 4.3 * 4.3 && MythicCombat.visible(this, prey)) {
            begin(BITE);
        } else {
            return false;
        }
        playSound(voice() + ".ability", 1.45F, 1F);
        return true;
    }

    private boolean startBreach(boolean strike) {
        int surface = surfaceY();
        double ascent = surface - height * 0.4 - posY;
        if (ascent < -0.8 || ascent > 20 || !canSwimAt(0, ascent, 0, true)) {
            nextSurface = 65;
            return false;
        }
        breachStrike = strike;
        if (strike) specialCooldown = settings().cooldown;
        nextSurface = 260 + rand.nextInt(170);
        goalY = posY + ascent;
        strikes = 0;
        begin(BREACH);
        playSound(voice() + ".ability", 1.45F, 0.82F);
        return true;
    }

    private void breach(int age) {
        if (prey != null && breachStrike && age < 34) {
            swimTowards(prey.posX, goalY, prey.posZ, 0.48, true);
        } else {
            swimTowards(posX, goalY, posZ, 0.44, true);
        }
        if (breachStrike && strikes == 0 && posY > goalY - 1.8) {
            strikes++;
            strikeAround(5.4, 1.3F, 1.05, 0.38);
            if (MythologyConfig.cetusBreaksBlocks) {
                MythicCombat.breakWeakBlocks(this, boundingBox.addCoord(forwardX() * 1.7, 0, forwardZ() * 1.7), 6, true);
            }
        }
        if (age >= 63 || (age >= 29 && posY >= goalY - 0.7)) {
            goalY = Math.max(3, posY - 5.5);
            begin(DIVE);
        }
    }

    private void attack(int action, int age) {
        if (action == LUNGE && age >= 8 && age < 22 && prey != null) {
            swimTowards(prey.posX, Math.min(prey.posY, surfaceY() - height + 0.7), prey.posZ, 0.72, true);
        } else {
            stopSwimming();
        }
        if (action == LUNGE && age == 20) {
            strikeAround(4.7, 1.45F, 0.88, 0.2);
        } else if (action == SWEEP && age == 13) {
            strikeAround(6.0, 0.9F, 1.44, 0.25);
        } else if (action == BITE && age == 8 && prey != null && MythicCombat.distanceToBody(this, prey) <= 4.7 * 4.7
                && MythicCombat.visible(this, prey)) {
            MythicCombat.hit(this, prey, settings().damage);
        }
        if (age >= (action == LUNGE ? 33 : 24)) endAttack(14);
    }

    private void strikeAround(double radius, float multiplier, double knockback, double lift) {
        AxisAlignedBB area = boundingBox.expand(radius, 2.5, radius);
        for (Object entry : worldObj.getEntitiesWithinAABBExcludingEntity(this, area)) {
            Entity victim = (Entity) entry;
            boolean valid = boat(victim) || (victim instanceof EntityLivingBase && !(victim instanceof EntityMythicSeaMonster));
            if (valid && (victim.ridingEntity == null || !boat(victim.ridingEntity))
                    && MythicCombat.distanceToBody(this, victim) <= radius * radius && MythicCombat.visible(this, victim)
                    && MythicCombat.hit(this, victim, settings().damage * multiplier)) {
                MythicCombat.push(this, victim, knockback, lift);
            }
        }
    }

    private void endAttack(int recovery) {
        attackDelay = recovery;
        begin(0);
    }

    private void roam() {
        if (--roamDelay <= 0 || getDistanceSq(goalX, goalY, goalZ) < 2) {
            roamDelay = 38 + rand.nextInt(32);
            goalX = posX + forwardX() * 8 + rand.nextInt(13) - 6;
            goalZ = posZ + forwardZ() * 8 + rand.nextInt(13) - 6;
            goalY = MathHelper.clamp_double(posY + rand.nextInt(9) - 4, 3, Math.max(3, surfaceY() - height - 1));
        }
        swimTowards(goalX, goalY, goalZ, 0.25, false);
    }

    private double forwardX() { return -MathHelper.sin(rotationYaw * 0.017453292F); }
    private double forwardZ() { return MathHelper.cos(rotationYaw * 0.017453292F); }

    @Override
    protected void dropFewItems(boolean playerKill, int looting) {
        dropItem(MythologyItems.cetusTooth, 2 + rand.nextInt(2 + looting));
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("NextBreach", nextSurface);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        nextSurface = Math.max(40, nbt.getInteger("NextBreach"));
    }
}
