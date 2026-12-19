package com.hbm.entity.mob.mythology;

import com.hbm.config.MythologyConfig;
import com.hbm.config.MythologyConfig.Creature;
import com.hbm.items.MythologyItems;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

public final class EntityCetus extends EntityMythicSeaMonster {
    public static final int BITE = 1, LUNGE = 2, SWEEP = 3, BREACH = 4, DIVE = 5;
    private final CetusPose pose = new CetusPose();
    private long poseTick = Long.MIN_VALUE;
    private final EntityCetusPart[] parts = new EntityCetusPart[CetusPose.PARTS];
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
        ignoreFrustumCheck = true;
        nextSurface = 220 + rand.nextInt(180);
    }

    @Override protected Creature settings() { return MythologyConfig.CETUS; }
    @Override protected String voice() { return "hbm:mythology.cetus"; }
    @Override protected Item getDropItem() { return MythologyItems.cetusTooth; }
    @Override public int getMaxSpawnedInChunk() { return 1; }

    @Override
    public boolean getCanSpawnHere() {
        int surface = surfaceY();
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ);
        if (!super.getCanSpawnHere() || surface - posY < 14 || surface - posY > 19
                || !MythologySpawning.oceanBasin(worldObj, x, surface, z, 34, 25)) return false;
        refreshPose();
        for (int part = 0; part < CetusPose.PARTS; part++) {
            AxisAlignedBB region = region(part, 0, 0, 0, .8);
            if (!MythicCombat.loaded(worldObj, region) || !worldObj.getCollidingBoundingBoxes(this, region).isEmpty()) return false;
        }
        return true;
    }

    public void hydratePose(CetusPose target, float partial) {
        target.update(getMythicAction().current(), getMythicAction().age() + partial,
            (float) (worldObj.getTotalWorldTime() % 4096) + partial);
    }

    private void refreshPose() {
        long tick = worldObj.getTotalWorldTime();
        if (poseTick == tick) return;
        poseTick = tick;
        hydratePose(pose, 0);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        refreshPose();
        if (!worldObj.isRemote && isEntityAlive() && (ticksExisted == 1 || ticksExisted % 10 == 0)) ensureParts();
    }

    void movePart(EntityCetusPart part) {
        int slot = part.slot();
        if (slot < 0 || slot >= CetusPose.PARTS) return;
        part.moveTo(partX(slot), posY + pose.partY(slot), partZ(slot));
    }

    private void ensureParts() {
        for (int i = 0; i < parts.length; i++) {
            EntityCetusPart existing = parts[i];
            if (existing != null && !existing.isDead && existing.addedToChunk) continue;
            if (existing != null) existing.setDead();
            if (!worldObj.blockExists(MathHelper.floor_double(partX(i)), 1, MathHelper.floor_double(partZ(i)))) continue;
            EntityCetusPart part = new EntityCetusPart(worldObj);
            part.attach(this, i);
            if (worldObj.spawnEntityInWorld(part)) parts[i] = part;
        }
    }

    @Override
    public void setDead() {
        super.setDead();
        if (parts != null) for (EntityCetusPart part : parts) if (part != null) part.setDead();
    }

    @Override protected float swimTurnRate() { return 2.2F; }

    @Override
    public boolean isInRangeToRenderDist(double distanceSquared) {
        return distanceSquared < 192 * 192;
    }

    @Override
    protected boolean canSwimAt(double dx, double dy, double dz, boolean broach) {
        if (!super.canSwimAt(dx, dy, dz, broach)) return false;
        if (dx == 0 && dz == 0 && Math.abs(dy) < .7) return true;
        // Sample the rear, body, neck, and skull before choosing a new direction.
        for (int part = 1; part < CetusPose.PARTS; part += 3) {
            AxisAlignedBB region = region(part, dx, dy, dz, -.65);
            if (!MythicCombat.loaded(worldObj, region)) return false;
            int x = MathHelper.floor_double(partX(part) + dx), z = MathHelper.floor_double(partZ(part) + dz);
            int y = MathHelper.floor_double(posY + pose.partY(part) + dy);
            Material center = worldObj.getBlock(x, y, z).getMaterial();
            Material bottom = worldObj.getBlock(x, MathHelper.floor_double(region.minY), z).getMaterial();
            if (center.blocksMovement() || bottom.blocksMovement()) return false;
        }
        return true;
    }

    private AxisAlignedBB region(int part, double dx, double dy, double dz, double padding) {
        double x = partX(part) + dx, y = posY + pose.partY(part) + dy, z = partZ(part) + dz;
        double radius = CetusPose.partRadius(part) + padding, halfHeight = CetusPose.partHalfHeight(part) + padding;
        return AxisAlignedBB.getBoundingBox(x - radius, y - halfHeight, z - radius, x + radius, y + halfHeight, z + radius);
    }

    private double partX(int part) {
        double angle = Math.toRadians(rotationYaw);
        return posX + pose.partX(part) * Math.cos(angle) - pose.partZ(part) * Math.sin(angle);
    }

    private double partZ(int part) {
        double angle = Math.toRadians(rotationYaw);
        return posZ + pose.partX(part) * Math.sin(angle) + pose.partZ(part) * Math.cos(angle);
    }

    @Override
    protected void tickEncounter() {
        refreshPose();
        if (nextSurface > 0) nextSurface--;
        if (attackDelay > 0) attackDelay--;
        if (prey != null && (!isPrey(prey) || getDistanceSqToEntity(prey) > 65 * 65)) prey = null;
        if (--scanDelay <= 0) {
            scanDelay = 22 + rand.nextInt(9);
            scanForPrey();
        }

        int action = getMythicAction().current();
        int age = getMythicAction().age();
        if (action == BREACH) {
            breach(age);
        } else if (action == DIVE) {
            swimTowards(posX + forwardX() * 5, goalY, posZ + forwardZ() * 5, 0.32, true);
            if (age >= 37 || posY < goalY + 0.5) endAttack(12);
        } else if (action != 0) {
            attack(action, age);
        } else if (prey != null && engage()) {
            return;
        } else if (nextSurface == 0 && startBreach(false)) {
            return;
        } else if (prey != null) {
            double swimY = Math.min(prey.posY - 13, surfaceY() - 14);
            swimTowards(prey.posX, swimY, prey.posZ, .32, true);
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
        double best = prey == null ? 54 * 54 : getDistanceSqToEntity(prey);
        for (Object entry : worldObj.getEntitiesWithinAABBExcludingEntity(this, boundingBox.expand(54, 24, 54))) {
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
        int nose = CetusPose.PARTS - 1;
        double distance = distanceToPart(nose, prey);
        if (settings().specialAbilities && specialCooldown == 0 && distanceToPart(1, prey) <= 3.5 * 3.5) {
            specialCooldown = settings().cooldown;
            begin(SWEEP);
        } else if (settings().specialAbilities && specialCooldown == 0 && distance <= 8 * 8 && visibleFromPart(nose, prey)) {
            if (prey.posY > posY + pose.partY(nose) && startBreach(true)) return true;
            specialCooldown = settings().cooldown;
            begin(LUNGE);
        } else if (distance <= 3.2 * 3.2 && visibleFromPart(nose, prey)) {
            begin(BITE);
        } else {
            return false;
        }
        playSound(voice() + ".ability", 1.45F, 1F);
        return true;
    }

    private boolean startBreach(boolean strike) {
        double ascent = surfaceY() - 12.5 - posY;
        if (ascent < -.8 || ascent > 12 || !canSwimAt(0, Math.min(ascent, 2), 0, true)) {
            nextSurface = 65;
            return false;
        }
        breachStrike = strike;
        if (strike) specialCooldown = settings().cooldown;
        nextSurface = 290 + rand.nextInt(180);
        goalY = posY + ascent;
        strikes = 0;
        begin(BREACH);
        playSound(voice() + ".ability", 1.45F, 0.82F);
        return true;
    }

    private void breach(int age) {
        double targetX = prey != null && breachStrike && age < 29 ? prey.posX : posX;
        double targetZ = prey != null && breachStrike && age < 29 ? prey.posZ : posZ;
        swimTowards(targetX, goalY, targetZ, .38, true);
        if (breachStrike && strikes == 0 && age >= 25) {
            strikes++;
            int nose = CetusPose.PARTS - 1;
            strikeAround(nose, 3.3, 1.3F, 1.05, .38);
            if (MythologyConfig.cetusBreaksBlocks) MythicCombat.breakWeakBlocks(this, region(nose, 0, 0, 0, .4), 6, true);
        }
        if (age >= 57) {
            goalY = Math.max(3, posY - 6);
            begin(DIVE);
        }
    }

    private void attack(int action, int age) {
        int nose = CetusPose.PARTS - 1;
        if (action == LUNGE && age >= 7 && age < 19 && prey != null) {
            swimTowards(prey.posX, Math.min(prey.posY - 13, surfaceY() - 13), prey.posZ, .54, true);
        } else {
            stopSwimming();
        }
        if (action == LUNGE && age == 18) {
            strikeAround(nose, 3.5, 1.45F, .88, .2);
        } else if (action == SWEEP && age == 13) {
            strikeAround(1, 3.6, .9F, 1.44, .25);
        } else if (action == BITE && age == 8 && prey != null && distanceToPart(nose, prey) <= 3.4 * 3.4
                && visibleFromPart(nose, prey)) {
            MythicCombat.hit(this, prey, settings().damage);
        }
        if (age >= (action == LUNGE ? 33 : action == SWEEP ? 29 : 24)) endAttack(14);
    }

    private double distanceToPart(int part, Entity target) {
        double x = partX(part), y = posY + pose.partY(part), z = partZ(part);
        AxisAlignedBB box = target.boundingBox;
        double dx = x - MathHelper.clamp_double(x, box.minX, box.maxX);
        double dy = y - MathHelper.clamp_double(y, box.minY, box.maxY);
        double dz = z - MathHelper.clamp_double(z, box.minZ, box.maxZ);
        return dx * dx + dy * dy + dz * dz;
    }

    private boolean visibleFromPart(int part, Entity target) {
        double x = partX(part), y = posY + pose.partY(part), z = partZ(part);
        AxisAlignedBB ray = AxisAlignedBB.getBoundingBox(Math.min(x, target.posX), 0, Math.min(z, target.posZ),
            Math.max(x, target.posX), 1, Math.max(z, target.posZ));
        return MythicCombat.loaded(worldObj, ray) && worldObj.rayTraceBlocks(Vec3.createVectorHelper(x, y, z),
            Vec3.createVectorHelper(target.posX, target.posY + target.height * .5, target.posZ)) == null;
    }

    private void strikeAround(int part, double radius, float multiplier, double knockback, double lift) {
        AxisAlignedBB area = region(part, 0, 0, 0, radius);
        for (Object entry : worldObj.getEntitiesWithinAABBExcludingEntity(this, area)) {
            Entity victim = (Entity) entry;
            boolean valid = boat(victim) || (victim instanceof EntityLivingBase && !(victim instanceof EntityMythicSeaMonster));
            if (valid && (victim.ridingEntity == null || !boat(victim.ridingEntity))
                    && distanceToPart(part, victim) <= radius * radius && visibleFromPart(part, victim)
                    && MythicCombat.hit(this, victim, settings().damage * multiplier)) {
                double x = victim.posX - partX(part), z = victim.posZ - partZ(part);
                double length = Math.max(.1, Math.sqrt(x * x + z * z));
                victim.addVelocity(x / length * knockback, lift, z / length * knockback);
                victim.velocityChanged = true;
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
            goalY = MathHelper.clamp_double(posY + rand.nextInt(9) - 4, 3, Math.max(3, surfaceY() - 16));
        }
        swimTowards(goalX, goalY, goalZ, .24, false);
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
