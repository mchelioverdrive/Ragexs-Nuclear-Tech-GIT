package com.hbm.tileentity.machine;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import api.hbm.energymk2.EnergyUnits;
import api.hbm.energymk2.IEnergyReceiverMK2;
import com.hbm.blocks.machine.BlockRestraintDevice;
import com.hbm.blocks.machine.BlockRestraintDevice.Kind;
import com.hbm.config.RestraintConfig;
import com.hbm.handler.restraint.ExecutionCredit;
import com.hbm.handler.restraint.ExecutionDeviceEffects;
import com.hbm.handler.restraint.ExecutionDeviceEffects.Cue;
import com.hbm.handler.restraint.RestraintState;
import com.hbm.handler.restraint.Restraints;
import com.hbm.items.ModItems;
import com.hbm.sound.AudioWrapper;
import com.hbm.sound.PositionedAudio;
import com.hbm.tileentity.TileEntityMachineBase;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.util.ForgeDirection;

/** Shared occupancy protocol. The entity UUID and per-placement token must agree on both ends. */
public class TileEntityRestraintDevice extends TileEntityMachineBase implements IEnergyReceiverMK2 {
    public UUID token = UUID.randomUUID(), captive;
    public boolean active, locked;
    public int temperature = 20, burnTicks, cycle;
    public long energyQuanta;
    public float captiveHeight = 1.8F;
    private int missingTicks, cachedEntity = -1;
    private UUID armedBy;
    protected UUID operator;
    private long armedUntil;
    private boolean armedSneakReleased;
    public float hatch, previousHatch, straps, previousStraps;
    private int clientCycle;
    private long clientCycleAt;
    private boolean clientInitialized;
    private boolean collisionCellsChecked;
    private AudioWrapper dischargeAudio;

    private boolean bullHeating, bullStruggling;
    private int bullScreamDelay, bullRattleDelay;
    private int bullScreamSequence, bullRattleSequence;
    private BullVoice bullVoice = BullVoice.OTHER;
    private float bullScreamPitch, bullRattlePitch;
    private boolean playBullScream, playBullRattle;
    private AudioWrapper bullFireAudio, bullScreamAudio, bullRattleAudio;

    private enum BullVoice {
        PLAYER("hbm:block.bullScream"), VILLAGER("mob.villager.hit"), ZOMBIE("mob.zombie.hurt"),
        SKELETON("mob.skeleton.hurt"), OTHER("game.neutral.hurt");

        private static final BullVoice[] VALUES = values();
        private final String sound;

        BullVoice(String sound) { this.sound = sound; }

        static BullVoice of(EntityLivingBase occupant) {
            if(occupant instanceof EntityPlayer) return PLAYER;
            if(occupant instanceof EntityVillager) return VILLAGER;
            if(occupant instanceof EntityZombie) return ZOMBIE;
            if(occupant instanceof EntitySkeleton) return SKELETON;
            return OTHER;
        }
    }

    public TileEntityRestraintDevice() { this(1); }
    protected TileEntityRestraintDevice(int slots) { super(slots); }
    public Kind kind() {
        return getBlockType() instanceof BlockRestraintDevice ? ((BlockRestraintDevice) getBlockType()).kind : Kind.GUILLOTINE;
    }
    @Override public String getName() { return "container.restraint_device"; }
    @Override public int getInventoryStackLimit() { return kind().isHanging() ? 1 : 16; }
    @Override public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return slot == 0 && stack != null && (kind().isHanging() ? stack.getItem() == ModItems.noose : kind() == Kind.TABLE ? stack.getItem() == ModItems.injection_terminal
                : kind() == Kind.BULL && TileEntityFurnace.getItemBurnTime(stack) > 0 && !stack.getItem().hasContainerItem(stack));
    }
    @Override public int[] getAccessibleSlotsFromSide(int side) { return kind() == Kind.BULL || kind() == Kind.TABLE ? new int[] {0} : new int[0]; }
    @Override public boolean canExtractItem(int slot, ItemStack stack, int side) { return !active && (!kind().isHanging() || captive == null); }

    public boolean hasNoose() { return kind().isHanging() && isItemValidForSlot(0, slots[0]); }

    public boolean owns(EntityLivingBase e) {
        RestraintState s = RestraintState.get(e);
        return e.getUniqueID().equals(captive) && s.occupied() && token.equals(s.deviceToken)
                && s.dimension == worldObj.provider.dimensionId && s.x == xCoord && s.y == yCoord && s.z == zCoord;
    }
    public EntityLivingBase occupant() {
        return occupant(false);
    }

    protected EntityLivingBase occupant(boolean searchNow) {
        if(captive == null) return null;
        if(cachedEntity >= 0 && worldObj.getEntityByID(cachedEntity) instanceof EntityLivingBase) {
            EntityLivingBase e = (EntityLivingBase) worldObj.getEntityByID(cachedEntity);
            if(owns(e) && e.isEntityAlive()) return e;
        }
        if(!searchNow && worldObj.getTotalWorldTime() % 20 != 0) return null;
        List<EntityLivingBase> local = worldObj.getEntitiesWithinAABB(EntityLivingBase.class,
                AxisAlignedBB.getBoundingBox(xCoord - 4, yCoord - 2, zCoord - 4, xCoord + 5, yCoord + 5, zCoord + 5));
        for(EntityLivingBase e : local) if(owns(e) && e.isEntityAlive()) { cachedEntity = e.getEntityId(); return e; }
        return null;
    }

    protected boolean canCapture(EntityLivingBase e) {
        if(worldObj.isRemote || !RestraintConfig.deviceEnabled(kind()) || captive != null || active || locked
                || !isOccupantCompatible(e) || e.worldObj != worldObj || e.ridingEntity != null || e.riddenByEntity != null
                || e.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) > 36) return false;
        RestraintState s = RestraintState.get(e);
        return !s.occupied() && (s.cuffs || s.jacket || s.incapacitated() || canCaptureUnrestrained(e)) && (!kind().isHanging() || hasNoose())
                && (kind() != Kind.BULL || temperature <= RestraintConfig.bullSafeTemperature && e.height <= 2.1F);
    }

    protected boolean canCaptureUnrestrained(EntityLivingBase e) { return false; }

    public boolean capture(EntityLivingBase e) {
        if(!canCapture(e)) return false;
        RestraintState s = RestraintState.get(e);
        captive = e.getUniqueID(); cachedEntity = e.getEntityId(); missingTicks = 0;
        captiveHeight = e.height;
        s.device = true; s.deviceToken = token; s.dimension = worldObj.provider.dimensionId;
        s.x = xCoord; s.y = yCoord; s.z = zCoord; s.escort = null;
        armedBy = null;
        position(e); Restraints.changed(e); sync();
        sound(kind().isHanging() ? "step.cloth" : "hbm:door.lever", 0.7F);
        return true;
    }

    protected boolean isOccupantCompatible(EntityLivingBase e) {
        return Restraints.compatible(e);
    }

    public float yaw() {
        return BlockRestraintDevice.modelYaw(getBlockMetadata());
    }
    public Vec3 local(double x, double y, double z) {
        double angle = Math.toRadians(yaw());
        return Vec3.createVectorHelper(xCoord + 0.5 + x * Math.cos(angle) + z * Math.sin(angle), yCoord + y,
                zCoord + 0.5 - x * Math.sin(angle) + z * Math.cos(angle));
    }
    public void position(EntityLivingBase e) {
        if(owns(e)) cachedEntity = e.getEntityId();
        Vec3 p = occupantAnchor();
        e.setPosition(p.xCoord, p.yCoord, p.zCoord);
        e.rotationYaw = e.rotationYawHead = e.renderYawOffset = -yaw();
        e.rotationPitch = 0;
        e.motionX = e.motionY = e.motionZ = 0; e.fallDistance = 0;
        RestraintState s = RestraintState.get(e);
        s.anchorX = p.xCoord; s.anchorY = p.yCoord; s.anchorZ = p.zCoord; s.anchored = true;
    }

    protected Vec3 occupantAnchor() {
        if(kind().isHanging()) return hangingPosition(active ? cycle : 0);
        return local(0, kind() == Kind.TABLE ? 0.92 : kind() == Kind.BULL ? 0.65 : kind() == Kind.CHAIR ? 0.02 : 0.25, 0);
    }

    protected final void emitExecutionEffect(Cue cue, EntityLivingBase occupant, Vec3 origin) {
        ExecutionDeviceEffects.emit(worldObj, cue, origin, yaw(), occupant);
    }

    public void bladeDeathEffect(EntityLivingBase occupant) {
        if(active && kind().isBlade()) emitExecutionEffect(Cue.BLADE_DEATH, occupant, local(0, kind().isExpansion() ? 0.95 : 1.72, 0.2));
    }

    public boolean isBladeDamage(DamageSource source) { return source == Restraints.BLADE; }

    private boolean effectPulse() { return (worldObj.getTotalWorldTime() + xCoord + zCoord) % 6L == 0; }

    public static float hangingDrop(float time) { return Math.min(1F, Math.max(0F, time / 12F)) * 0.55F; }
    public static float hangingSway(float time) { return (float) Math.sin(time * 0.18F) * Math.min(1F, time / 12F) * 0.06F; }
    public Vec3 hangingPosition(float time) { return local(hangingSway(time), 1 - hangingDrop(time), 0); }

    public boolean release(boolean forced) {
        if(worldObj.isRemote || !forced && (active || locked || temperature > RestraintConfig.bullSafeTemperature)) return false;
        EntityLivingBase e = occupant(true);
        if(e == null && cachedEntity >= 0 && worldObj.getEntityByID(cachedEntity) instanceof EntityLivingBase) {
            EntityLivingBase candidate = (EntityLivingBase) worldObj.getEntityByID(cachedEntity);
            if(owns(candidate)) e = candidate;
        }
        if(e == null && captive != null && !forced) return false;
        if(e != null) {
            Vec3 exit = exit(e);
            if(exit == null && !forced) return false;
            if(exit != null) e.setPosition(exit.xCoord, exit.yCoord, exit.zCoord);
            Restraints.clearDevice(e);
        }
        forget(); return true;
    }
    private Vec3 exit(EntityLivingBase e) {
        for(int radius = 2; radius <= 4; ++radius) for(int height = 0; height <= 2; ++height) for(int side = 0; side < 4; ++side) {
            double angle = side * Math.PI / 2;
            Vec3 p = local(Math.sin(angle) * radius, height, Math.cos(angle) * radius);
            int bx = MathHelper.floor_double(p.xCoord), by = MathHelper.floor_double(p.yCoord), bz = MathHelper.floor_double(p.zCoord);
            if(!worldObj.blockExists(bx, by, bz) || !worldObj.isSideSolid(bx, by - 1, bz, ForgeDirection.UP)) continue;
            AxisAlignedBB box = e.boundingBox.getOffsetBoundingBox(p.xCoord - e.posX, p.yCoord - e.posY, p.zCoord - e.posZ);
            if(worldObj.getCollidingBoundingBoxes(e, box).isEmpty() && !worldObj.isAnyLiquid(box)) return p;
        }
        return null;
    }
    public void forget() {
        captive = null; cachedEntity = -1; missingTicks = 0; armedBy = null; operator = null;
        if(kind() == Kind.BULL) setBullSoundState(false, false);
        if(kind() != Kind.GUILLOTINE && !kind().isMechanical()) setActive(false);
        sync();
    }
    public void destroy() { release(true); setActive(false); }

    public boolean interact(EntityPlayer player) {
        if(worldObj.isRemote || !isUseableByPlayer(player) || Restraints.blocked(player)) return false;
        if(!RestraintConfig.deviceEnabled(kind())) { Restraints.message(player, "restraint.disabled"); return true; }
        ItemStack held = player.getHeldItem();
        if(held != null && isItemValidForSlot(0, held) && !active) {
            if(slots[0] == null || slots[0].isItemEqual(held) && ItemStack.areItemStackTagsEqual(slots[0], held) && slots[0].stackSize < getInventoryStackLimit()) {
                if(slots[0] == null) { slots[0] = held.copy(); slots[0].stackSize = 1; } else ++slots[0].stackSize;
                Restraints.consume(player, held); sync();
                if(kind().isHanging()) sound("step.cloth", 0.6F);
                return true;
            }
        }
        if((held == null && !player.isSneaking() || held != null && held.getItem() == net.minecraft.init.Items.lead) && captive == null) {
            if(tryCaptureEscorted(player)) return true;
            if(held != null) { Restraints.message(player, "restraint.no_captive"); return true; }
        }
        if(held != null) { Restraints.message(player, "restraint.controls"); return true; }
        if(player.isSneaking()) {
            if(kind() == Kind.BULL) {
                if(active) { setActive(false); sync(); Restraints.message(player, "restraint.cooling"); }
                else if(temperature > RestraintConfig.bullSafeTemperature) Restraints.message(player, "restraint.hot", temperature);
                else if(captive != null && !locked) { locked = true; sound("hbm:block.closeDoor", 0.7F); sync(); }
                else if(locked) activate(player);
                else status(player);
            } else if(active && kind() == Kind.CHAIR) { setActive(false); sync(); }
            else activate(player);
            return true;
        }
        cancelConfirmation();
        if(kind() == Kind.BULL && locked && !active && temperature <= RestraintConfig.bullSafeTemperature) {
            locked = false; sound("hbm:block.openDoor", 0.7F); sync();
        } else if(captive != null && !active && !locked) {
            if(!release(false)) Restraints.message(player, "restraint.no_exit");
        } else if(captive == null && slots[0] != null && !active) {
            ItemStack output = slots[0]; slots[0] = null; Restraints.give(player, output); sync();
        } else status(player);
        return true;
    }

    protected boolean tryCaptureEscorted(EntityPlayer player) {
        EntityLivingBase selected = findEscorted(player, e -> true);
        if(selected == null) return false;
        if(kind().isExpansion() && selected instanceof EntityPlayer && !((EntityPlayer) selected).canAttackPlayer(player)
                || !capture(selected)) Restraints.message(player, "restraint.no_captive");
        return true;
    }

    protected EntityLivingBase findEscorted(EntityPlayer player, Predicate<EntityLivingBase> eligible) {
        List<EntityLivingBase> nearby = worldObj.getEntitiesWithinAABB(EntityLivingBase.class,
                AxisAlignedBB.getBoundingBox(xCoord - 5, yCoord - 3, zCoord - 5, xCoord + 6, yCoord + 4, zCoord + 6));
        EntityLivingBase selected = null;
        double distance = Double.MAX_VALUE;
        for(EntityLivingBase e : nearby) {
            if(player.getUniqueID().equals(RestraintState.get(e).escort) && e.getDistanceSqToEntity(player) < distance && eligible.test(e)) {
                selected = e; distance = e.getDistanceSqToEntity(player);
            }
        }
        return selected;
    }

    private void activate(EntityPlayer player) {
        EntityLivingBase e = occupant(true);
        if(active || e == null || !mayActivateOn(e, player) || kind() == Kind.BULL && !locked || kind() == Kind.CHAIR && energyQuanta < RestraintConfig.chairQuantaPerTick * 20L
                || kind().isHanging() && !hasNoose()
                || kind() == Kind.TABLE && !isItemValidForSlot(0, slots[0]) || kind() == Kind.TABLE && RestraintState.get(e).terminal > 0
                || kind() == Kind.BULL && burnTicks <= 0 && !isItemValidForSlot(0, slots[0])) {
            Restraints.message(player, "restraint.not_ready"); return;
        }
        if(!confirmActivation(player)) return;
        cycle = 0;
        if(kind() == Kind.TABLE) {
            if(!Restraints.compatible(e)) { Restraints.message(player, "restraint.not_ready"); return; }
            // Reserve exactly one dose on confirmation; apply it at the existing needle stroke.
            decrStackSize(0, 1);
        }
        rememberOperator(player); setActive(true); sync();
        sound(kind().isHanging() ? "random.door_open" : kind() == Kind.GUILLOTINE ? "hbm:block.pressOperate" : kind() == Kind.TABLE ? "random.fizz" : "hbm:door.lever", 0.8F);
    }

    protected boolean mayActivateOn(EntityLivingBase entity, EntityPlayer player) { return true; }
    protected void rememberOperator(EntityPlayer player) { operator = ExecutionCredit.playerId(player); }

    protected final boolean executionHit(EntityLivingBase victim, DamageSource source, float damage) {
        return ExecutionCredit.hit(victim, source, damage, operator);
    }

    protected boolean confirmActivation(EntityPlayer player) {
        long now = worldObj.getTotalWorldTime();
        if(!player.getUniqueID().equals(armedBy) || now > armedUntil) {
            armedBy = player.getUniqueID(); armedUntil = now + 60; armedSneakReleased = false;
        } else if(armedSneakReleased) {
            armedBy = null;
            return true;
        }
        Restraints.message(player, "restraint.confirm");
        return false;
    }

    protected void cancelConfirmation() { armedBy = null; }

    private void status(EntityPlayer player) {
        Restraints.message(player, "restraint.status", captive == null ? "-" : captive.toString().substring(0, 8), temperature, energyQuanta / 2L);
        Restraints.message(player, "restraint.controls");
    }
    protected void sound(String name, float volume) { worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1, zCoord + 0.5, name, volume, 1F); }
    protected void sync() { markDirty(); markNetworkDirty(); if(worldObj != null && !worldObj.isRemote) networkPackNT(64); }
    protected void setActive(boolean value) {
        if(active == value) return;
        active = value; markDirty(); markNetworkDirty();
        if(!active && kind() != Kind.BULL) operator = null;
        if(!active && bullHeating) setBullSoundState(false, bullStruggling);
        if(kind() != Kind.WOODCHIPPER) worldObj.func_147451_t(xCoord, yCoord, zCoord);
    }

    protected EntityLivingBase trackOccupant() {
        if(armedBy != null) {
            EntityPlayer operator = worldObj.func_152378_a(armedBy);
            if(worldObj.getTotalWorldTime() > armedUntil || operator == null || !isUseableByPlayer(operator)) armedBy = null;
            else if(!operator.isSneaking()) armedSneakReleased = true;
        }
        EntityLivingBase e = occupant();
        if(captive != null && e == null) {
            if(++missingTicks > 200 && worldObj.checkChunksExist(xCoord - 4, yCoord, zCoord - 4, xCoord + 4, yCoord + 4, zCoord + 4)) forget();
        } else missingTicks = 0;
        if(e != null) position(e);
        return e;
    }

    protected EntityLivingBase updateOccupant() { return trackOccupant(); }

    @Override public void updateEntity() {
        if(worldObj.isRemote) {
            if(kind() == Kind.CHAIR && active) {
                if(dischargeAudio == null) {
                    dischargeAudio = com.hbm.main.MainRegistry.proxy.getLoopedSound("hbm:block.electricHum", xCoord, yCoord, zCoord, 0.6F, 12F, 1F);
                    dischargeAudio.startSound();
                }
            } else stopAudio();
            if(kind() == Kind.BULL) updateBullAudioClient();
            previousHatch = hatch; previousStraps = straps;
            hatch += ((locked ? 0F : 1F) - hatch) * 0.2F;
            straps += ((captive == null ? 0F : 1F) - straps) * 0.25F;
            return;
        }
        if(!collisionCellsChecked && worldObj.getTotalWorldTime() % 20 == 0)
            collisionCellsChecked = ((BlockRestraintDevice) getBlockType()).ensureCollisionCells(worldObj, xCoord, yCoord, zCoord);
        if(kind() == Kind.CHAIR && worldObj.getTotalWorldTime() % 20 == 0)
            for(ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) trySubscribe(worldObj, xCoord + dir.offsetX, yCoord + dir.offsetY, zCoord + dir.offsetZ, dir);
        EntityLivingBase e = updateOccupant();
        if(!RestraintConfig.deviceEnabled(kind())) {
            if(captive != null || locked || active) { locked = false; setActive(false); release(true); }
            return;
        }
        if(active && (captive == null || e != null)) {
            ++cycle;
            if(kind() == Kind.GUILLOTINE) {
                if(cycle == 5 && e != null) { executionHit(e, Restraints.BLADE, RestraintConfig.bladeDamage); sound("random.anvil_land", 0.8F); }
                if(cycle >= 45) setActive(false);
            } else if(kind() == Kind.CHAIR) {
                if(e == null || energyQuanta < RestraintConfig.chairQuantaPerTick) setActive(false);
                else {
                    setStoredEnergyQuanta(energyQuanta - RestraintConfig.chairQuantaPerTick);
                    if(cycle == 1 || effectPulse()) emitExecutionEffect(Cue.CHAIR_DISCHARGE, e, local(0, 1.92, 0.05));
                    if(cycle % 20 == 0) { executionHit(e, Restraints.ELECTRIC, RestraintConfig.electricDamage); sound("hbm:weapon.sparkShoot", 0.35F); }
                }
            } else if(kind() == Kind.TABLE) {
                // cycle is saved with the device, so reloads cannot repeat an already passed stroke.
                if(cycle == 15 && e != null && Restraints.inject(e, operator)) emitExecutionEffect(Cue.INJECTION, e, local(0.25, 1.22, -0.15));
                if(cycle >= 40 || e == null) setActive(false);
            }
            else if(kind().isHanging()) {
                if(cycle == 12) {
                    sound("step.cloth", 0.8F);
                    if(e != null) emitExecutionEffect(Cue.TRAPDOOR, e, local(0.48, 0.87, 0));
                }
                if(cycle >= 80 && e != null) {
                    if(kind() == Kind.HANGING) executionHit(e, Restraints.HANGING, Math.max(10000F, e.getMaxHealth() * 2F));
                    else if(RestraintConfig.deviceDamage(kind()) > 0) executionHit(e, Restraints.RIB_HANGING, RestraintConfig.deviceDamage(kind()));
                    // Respect damage cancellation/immunity, returning a surviving captive to the idle platform.
                    setActive(false); sync();
                }
            }
        }
        if(kind() == Kind.BULL) {
            boolean heating = false;
            if(active && locked && e != null) {
                if(burnTicks <= 0 && isItemValidForSlot(0, slots[0])) {
                    burnTicks = TileEntityFurnace.getItemBurnTime(slots[0]); decrStackSize(0, 1); markDirty();
                }
                if(burnTicks > 0) {
                    heating = true;
                    --burnTicks;
                    if(worldObj.getTotalWorldTime() % 10 == 0) temperature = Math.min(RestraintConfig.bullMaxTemperature, temperature + 5);
                    if(!bullHeating || effectPulse()) emitExecutionEffect(Cue.BULL_HEAT, e, local(0, 0, 0));
                } else setActive(false);
            }
            if(!active && temperature > 20 && worldObj.getTotalWorldTime() % 10 == 0) --temperature;
            boolean hurt = false;
            if(e != null && temperature > 80 && worldObj.getTotalWorldTime() % 20 == 0) {
                float health = e.getHealth(), absorption = e.getAbsorptionAmount();
                executionHit(e, DamageSource.inFire, RestraintConfig.bullDamage * (temperature - 20) / 100F);
                hurt = e.getHealth() < health || e.getAbsorptionAmount() < absorption;
            }
            // Damage can release the occupant synchronously through the restraint death handler.
            updateBullSounds(e != null && e.isEntityAlive() && owns(e) ? e : null, heating && active, hurt);
        }
        if(kind().isHanging() && e != null && e.isEntityAlive() && owns(e)) position(e);
        if(active || temperature > 20 || burnTicks > 0) markDirty();
        networkPackNTIfDirty(64);
    }

    private void updateBullSounds(EntityLivingBase occupant, boolean heating, boolean hurt) {
        // Restraints hold captives still. An awake captive behind the locked hatch can rattle it.
        setBullSoundState(heating && occupant != null, locked && occupant != null && !RestraintState.get(occupant).incapacitated());
        if(bullHeating) {
            int healthDelay = Math.round(32F * MathHelper.clamp_float(occupant.getHealth() / occupant.getMaxHealth(), 0F, 1F));
            if(hurt) bullScreamDelay = Math.min(bullScreamDelay, 18 + healthDelay);
            if(--bullScreamDelay <= 0) {
                bullScreamDelay = 20 + healthDelay + worldObj.rand.nextInt(18);
                bullVoice = BullVoice.of(occupant);
                bullScreamPitch = 0.90F + worldObj.rand.nextFloat() * 0.25F;
                ++bullScreamSequence;
                markNetworkDirty();
            }
        }
        if(bullStruggling && --bullRattleDelay <= 0) {
            bullRattleDelay = 34 + worldObj.rand.nextInt(30);
            bullRattlePitch = 1.10F + worldObj.rand.nextFloat() * 0.20F;
            ++bullRattleSequence;
            markNetworkDirty();
        }
    }

    private void setBullSoundState(boolean heating, boolean struggling) {
        if(bullHeating != heating || bullStruggling != struggling) markNetworkDirty();
        bullHeating = heating;
        bullStruggling = struggling;
        if(!heating) bullScreamDelay = 0;
        if(!struggling) bullRattleDelay = 0;
    }

    @SideOnly(Side.CLIENT)
    private void updateBullAudioClient() {
        if(bullHeating && (bullFireAudio == null || worldObj.getTotalWorldTime() % 20 == 0 && !bullFireAudio.isPlaying())) {
            bullFireAudio = replaceBullAudio(bullFireAudio, "fire.fire", 0.2F, 1F, yCoord + 0.25F, true);
        }
        if(playBullScream) {
            bullScreamAudio = replaceBullAudio(bullScreamAudio, bullVoice.sound, 0.85F, bullScreamPitch, yCoord + 1F, false);
            playBullScream = false;
        }
        if(playBullRattle) {
            bullRattleAudio = replaceBullAudio(bullRattleAudio, "hbm:door.sliding_seal_stop", 0.45F, bullRattlePitch, yCoord + 1F, false);
            playBullRattle = false;
        }
    }

    @SideOnly(Side.CLIENT)
    private AudioWrapper replaceBullAudio(AudioWrapper previous, String name, float volume, float pitch, float y, boolean repeat) {
        if(previous != null) previous.stopSound();
        AudioWrapper sound = new PositionedAudio(name, xCoord + 0.5F, y, zCoord + 0.5F, volume, pitch, repeat);
        sound.startSound();
        return sound;
    }

    public float animationCycle(float partial) {
        if(!active) return 0;
        return Math.min(kind().isHanging() ? 80 : kind() == Kind.GUILLOTINE ? 45 : kind().isMechanical() ? 36 : 100000,
                clientCycle + Math.max(0L, worldObj.getTotalWorldTime() - clientCycleAt) + partial);
    }
    private static AudioWrapper stopSound(AudioWrapper audio) {
        if(audio != null) audio.stopSound();
        return null;
    }
    private void stopAudio() { if(dischargeAudio != null) { dischargeAudio.stopSound(); dischargeAudio = null; } }
    private void stopBullAudio() {
        bullFireAudio = stopSound(bullFireAudio);
        bullScreamAudio = stopSound(bullScreamAudio);
        bullRattleAudio = stopSound(bullRattleAudio);
        playBullScream = playBullRattle = false;
    }
    @Override public void onChunkUnload() { stopAudio(); stopBullAudio(); super.onChunkUnload(); }
    @Override public void invalidate() { stopAudio(); stopBullAudio(); super.invalidate(); }
    @Override public void serialize(ByteBuf b) {
        super.serialize(b); b.writeBoolean(active); b.writeBoolean(locked); b.writeInt(temperature); b.writeInt(cycle); b.writeLong(energyQuanta);
        b.writeBoolean(captive != null);
        if(captive != null) { b.writeLong(captive.getMostSignificantBits()); b.writeLong(captive.getLeastSignificantBits()); }
        if(kind().isHanging()) { b.writeBoolean(hasNoose()); b.writeFloat(captiveHeight); }
        if(kind() == Kind.BULL) {
            b.writeBoolean(bullHeating); b.writeBoolean(bullStruggling);
            b.writeInt(bullScreamSequence); b.writeByte(bullVoice.ordinal()); b.writeFloat(bullScreamPitch);
            b.writeInt(bullRattleSequence); b.writeFloat(bullRattlePitch);
        }
    }
    @Override public void deserialize(ByteBuf b) {
        super.deserialize(b); boolean wasActive = active;
        active = b.readBoolean(); locked = b.readBoolean(); temperature = b.readInt(); cycle = b.readInt(); energyQuanta = b.readLong();
        UUID previousCaptive = captive;
        captive = b.readBoolean() ? new UUID(b.readLong(), b.readLong()) : null;
        if(kind().isHanging()) {
            boolean noose = b.readBoolean(); captiveHeight = b.readFloat();
            slots[0] = noose ? new ItemStack(ModItems.noose) : null;
        }
        if(kind() == Kind.BULL && b.isReadable()) readBullSoundState(b, previousCaptive);
        if(!clientInitialized) {
            previousHatch = hatch = locked ? 0F : 1F;
            previousStraps = straps = captive == null ? 0F : 1F;
            clientInitialized = true;
        }
        clientCycle = cycle; clientCycleAt = worldObj == null ? 0 : worldObj.getTotalWorldTime();
        if(worldObj != null && wasActive != active && kind() != Kind.WOODCHIPPER) worldObj.func_147451_t(xCoord, yCoord, zCoord);
    }

    private void readBullSoundState(ByteBuf b, UUID previousCaptive) {
        bullHeating = b.readBoolean() && active && captive != null;
        bullStruggling = b.readBoolean() && locked && captive != null;
        int oldScream = bullScreamSequence, oldRattle = bullRattleSequence;
        bullScreamSequence = b.readInt(); bullVoice = BullVoice.VALUES[b.readUnsignedByte()]; bullScreamPitch = b.readFloat();
        bullRattleSequence = b.readInt(); bullRattlePitch = b.readFloat();

        // Initial chunk data and periodic syncs carry the latest cue without replaying it.
        boolean sameCaptive = clientInitialized && Objects.equals(previousCaptive, captive);
        if(!bullHeating) bullFireAudio = stopSound(bullFireAudio);
        if(!bullHeating || !sameCaptive) {
            bullScreamAudio = stopSound(bullScreamAudio);
            playBullScream = false;
        } else if(oldScream != bullScreamSequence) playBullScream = true;
        if(!bullStruggling || !sameCaptive) {
            bullRattleAudio = stopSound(bullRattleAudio);
            playBullRattle = false;
        } else if(oldRattle != bullRattleSequence) playBullRattle = true;
    }
    @Override public void writeToNBT(NBTTagCompound n) {
        super.writeToNBT(n);
        n.setString("restraintToken", token.toString()); if(captive != null) n.setString("captive", captive.toString());
        if(operator != null) n.setString("executionOperator", operator.toString());
        n.setBoolean("active", active); n.setBoolean("locked", locked);
        n.setInteger("temperature", temperature); n.setInteger("burnTicks", burnTicks); n.setInteger("cycle", cycle);
        n.setFloat("captiveHeight", captiveHeight);
        EnergyUnits.writeEnergyQuanta(n, energyQuanta);
    }
    @Override public void readFromNBT(NBTTagCompound n) {
        super.readFromNBT(n);
        UUID saved = RestraintState.uuid(n.getString("restraintToken")); if(saved != null) token = saved;
        captive = RestraintState.uuid(n.getString("captive"));
        operator = captive == null ? null : RestraintState.uuid(n.getString("executionOperator"));
        active = n.getBoolean("active"); locked = n.getBoolean("locked");
        temperature = Math.max(20, Math.min(RestraintConfig.bullMaxTemperature, n.getInteger("temperature")));
        burnTicks = Math.max(0, n.getInteger("burnTicks")); cycle = Math.max(0, n.getInteger("cycle"));
        captiveHeight = n.hasKey("captiveHeight") ? MathHelper.clamp_float(n.getFloat("captiveHeight"), 1.3F, 2.5F) : 1.8F;
        energyQuanta = Math.max(0, EnergyUnits.readEnergyQuanta(n, "power")); cachedEntity = -1;
    }
    @Override public boolean canConnect(ForgeDirection dir) { return kind() == Kind.CHAIR && dir != ForgeDirection.UNKNOWN; }
    @Override public long getStoredEnergyQuanta() { return energyQuanta; }
    @Override public long getEnergyCapacityQuanta() { return kind() == Kind.CHAIR ? RestraintConfig.chairQuantaPerTick * 100L : 0; }
    @Override public long getMaxInputQuantaPerTick() { return kind() == Kind.CHAIR ? RestraintConfig.chairQuantaPerTick * 2L : 0; }
    @Override public void setStoredEnergyQuanta(long value) { energyQuanta = Math.max(0, value); markDirty(); markNetworkDirty(); markPowerNetDirty(); }
    @Override public AxisAlignedBB getRenderBoundingBox() { return AxisAlignedBB.getBoundingBox(xCoord - 3, yCoord - 1, zCoord - 3, xCoord + 4, yCoord + 5, zCoord + 4); }
}
