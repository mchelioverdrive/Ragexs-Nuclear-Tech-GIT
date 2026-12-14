package com.hbm.entity.mob.mythology;

import java.util.ArrayList;

import com.hbm.config.MythologyConfig;
import com.hbm.items.MythologyItems;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.IShearable;

public final class EntityGoldenRam extends EntityAnimal implements IShearable {
    public static final int GRAZE = 1, FLY = 2, SHEAR = 3, BUTT = 4, LAND = 5;
    private static final int SHORN_WATCHER = 25;

    private final MythicAction action = new MythicAction(this);
    private int fleeceTicks;
    private int flightCooldown;
    private int groundDecision;
    private int retaliationTicks;
    private float flightYaw;
    private double flightHeight;
    private double flightSpeed;

    public EntityGoldenRam(World world) {
        super(world);
        setSize(1.35F, 1.55F);
        experienceValue = 12;
        flightCooldown = 180 + rand.nextInt(120);
        tasks.addTask(0, new EntityAISwimming(this));
        getNavigator().setCanSwim(true);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        MythicAction.init(this);
        dataWatcher.addObject(SHORN_WATCHER, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(MythologyConfig.RAM.health);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.25);
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    public boolean getCanSpawnHere() {
        return MythologyConfig.RAM.canSpawnNaturally() && worldObj.provider.dimensionId == 0 && super.getCanSpawnHere();
    }

    @Override
    public EntityAgeable createChild(EntityAgeable parent) {
        return null;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return false;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hit = super.attackEntityFrom(source, amount);
        if (hit && !worldObj.isRemote && source.getEntity() instanceof EntityLivingBase && source.getEntity() != this) {
            EntityLivingBase attacker = (EntityLivingBase) source.getEntity();
            if (MythicCombat.prey(attacker)) {
                setAttackTarget(attacker);
                retaliationTicks = 140;
                groundDecision = 0;
            }
        }
        return hit;
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        if (flightCooldown > 0) flightCooldown--;
        if (retaliationTicks > 0) retaliationTicks--;
        if (groundDecision > 0) groundDecision--;
        int state = action.current();
        int age = action.age();
        if (state == FLY || state == LAND) {
            fly(state, age);
            return;
        }
        if (state == SHEAR || state == GRAZE) {
            if (state == GRAZE && age == 34 && isShorn() && canGraze()) {
                fleeceTicks = Math.max(0, fleeceTicks - 40);
                if (fleeceTicks == 0) dataWatcher.updateObject(SHORN_WATCHER, (byte) 0);
            }
            if (age >= (state == GRAZE ? 40 : 21)) action.start(0);
            return;
        }

        EntityLivingBase target = getAttackTarget();
        if (target != null && (retaliationTicks == 0 || !MythicCombat.prey(target) || getDistanceSqToEntity(target) > 144)) {
            setAttackTarget(null);
            target = null;
        }
        if (state == BUTT) {
            if (age == 7 && target != null && MythicCombat.distanceToBody(this, target) < 5
                    && MythicCombat.visible(this, target) && MythicCombat.hit(this, target, MythologyConfig.RAM.damage)) {
                MythicCombat.push(this, target, 0.7, 0.3);
            }
            if (age >= 17) {
                action.start(0);
                groundDecision = 21;
            }
            return;
        }
        if (groundDecision > 0 || !onGround) return;
        if (target != null) {
            groundDecision = 14;
            getLookHelper().setLookPositionWithEntity(target, 35, 20);
            if (MythicCombat.distanceToBody(this, target) < 4 && MythicCombat.visible(this, target)) begin(BUTT);
            else MythicGround.path(this, target.posX, target.boundingBox.minY, target.posZ, 1.15);
            return;
        }
        if (MythologyConfig.RAM.specialAbilities && flightCooldown == 0 && rand.nextInt(4) == 0 && startFlight()) return;
        if (canGraze() && (isShorn() || rand.nextInt(3) == 0)) {
            begin(GRAZE);
        } else {
            groundDecision = 35 + rand.nextInt(35);
            if (getNavigator().noPath()) MythicGround.wander(this, 0.82);
        }
    }

    private boolean canGraze() {
        return onGround && !isInWater() && worldObj.getBlock(MathHelper.floor_double(posX),
            MathHelper.floor_double(boundingBox.minY) - 1, MathHelper.floor_double(posZ)) == Blocks.grass;
    }

    private void begin(int state) {
        getNavigator().clearPathEntity();
        action.start(state);
        if (state != GRAZE && state != LAND) playSound("hbm:mythology.golden_ram.ability", 0.8F, state == SHEAR ? 1.35F : 1F);
    }

    private boolean startFlight() {
        if (isInWater() || !clearFlight(0, 2.4, 0)) return false;
        flightYaw = rotationYaw + rand.nextInt(81) - 40;
        flightHeight = posY + 4 + rand.nextInt(4);
        flightSpeed = 0.32;
        begin(FLY);
        return true;
    }

    private boolean clearFlight(double dx, double dy, double dz) {
        AxisAlignedBB sweep = boundingBox.addCoord(dx, dy, dz);
        return sweep.maxY < worldObj.getHeight() && MythicCombat.loaded(worldObj, sweep.expand(1, 0, 1))
            && worldObj.getCollidingBoundingBoxes(this, sweep).isEmpty();
    }

    private void fly(int state, int age) {
        if (state == LAND && (onGround || isInWater() || age > 180)) {
            action.start(0);
            flightCooldown = MythologyConfig.RAM.cooldown + rand.nextInt(160);
            return;
        }
        if (state == FLY && (age > 100 || isInWater())) {
            begin(LAND);
            return;
        }
        double dy = state == LAND ? -0.18 : MathHelper.clamp_double((flightHeight - posY) * 0.09, -0.07, 0.27);
        for (int attempt = 0; attempt < 3; attempt++) {
            double vx = -MathHelper.sin(flightYaw * 0.017453292F) * flightSpeed;
            double vz = MathHelper.cos(flightYaw * 0.017453292F) * flightSpeed;
            if (clearFlight(vx * 3, Math.max(0, dy * 2), vz * 3)) {
                motionX = vx;
                motionZ = vz;
                rotationYaw = rotationYawHead = renderYawOffset = flightYaw;
                break;
            }
            flightYaw += attempt == 0 ? 65 : -125;
            motionX = motionZ = 0;
        }
        motionY = dy > 0 && !clearFlight(0, dy * 2, 0) ? -0.12 : dy;
        fallDistance = 0;
    }

    @Override
    protected void fall(float distance) {
        if (action.current() != FLY && action.current() != LAND) super.fall(distance);
    }

    public boolean isShorn() {
        return dataWatcher.getWatchableObjectByte(SHORN_WATCHER) != 0;
    }

    public MythicAction getMythicAction() {
        return action;
    }

    @Override
    public boolean isShearable(ItemStack tool, IBlockAccess world, int x, int y, int z) {
        return !isShorn() && isEntityAlive() && onGround && !isChild();
    }

    @Override
    public ArrayList<ItemStack> onSheared(ItemStack tool, IBlockAccess world, int x, int y, int z, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<>();
        if (!worldObj.isRemote && isShearable(tool, world, x, y, z)) {
            dataWatcher.updateObject(SHORN_WATCHER, (byte) 1);
            fleeceTicks = MythologyConfig.fleeceRegrowth;
            begin(SHEAR);
            drops.add(new ItemStack(MythologyItems.goldenFleece));
        }
        return drops;
    }

    @Override
    protected void dropFewItems(boolean playerKill, int looting) {
        dropItem(Items.feather, 2 + rand.nextInt(2 + looting));
        if (!isShorn()) dropItem(MythologyItems.goldenFleece, 1);
    }

    @Override protected String getLivingSound() { return "hbm:mythology.golden_ram.idle"; }
    @Override protected String getHurtSound() { return "hbm:mythology.golden_ram.hurt"; }
    @Override protected String getDeathSound() { return "hbm:mythology.golden_ram.death"; }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("FleeceTicks", fleeceTicks);
        nbt.setInteger("MythicFlightCooldown", flightCooldown);
        nbt.setBoolean("MythicAirborne", action.current() == FLY || action.current() == LAND);
        nbt.setFloat("MythicFlightYaw", flightYaw);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        fleeceTicks = Math.max(0, nbt.getInteger("FleeceTicks"));
        dataWatcher.updateObject(SHORN_WATCHER, fleeceTicks > 0 ? (byte) 1 : (byte) 0);
        flightCooldown = Math.max(40, nbt.getInteger("MythicFlightCooldown"));
        if (!worldObj.isRemote && nbt.getBoolean("MythicAirborne")) {
            flightYaw = nbt.getFloat("MythicFlightYaw");
            flightSpeed = 0.27;
            action.start(LAND);
        }
    }
}
