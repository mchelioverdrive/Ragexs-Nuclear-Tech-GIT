package com.hbm.tileentity.machine;

import java.util.List;

import com.hbm.blocks.machine.MachineWoodchipper;
import com.hbm.blocks.machine.BlockRestraintDevice.Kind;
import com.hbm.config.RestraintConfig;
import com.hbm.config.WoodchipperConfig;
import com.hbm.config.WoodchipperConfig.Values;
import com.hbm.handler.restraint.ExecutionDeviceEffects.Cue;
import com.hbm.handler.restraint.RestraintState;
import com.hbm.handler.restraint.Restraints;
import com.hbm.handler.restraint.VillagerFlesh;
import com.hbm.handler.restraint.WoodchipperAnimal;
import com.hbm.handler.restraint.WoodchipperStage;
import com.hbm.inventory.container.ContainerWoodchipper;
import com.hbm.inventory.gui.GUIWoodchipper;
import com.hbm.inventory.recipes.WoodchipperRecipes;
import com.hbm.main.MainRegistry;
import com.hbm.sound.AudioWrapper;
import com.hbm.tileentity.IGUIProvider;

import cpw.mods.fml.common.network.internal.FMLNetworkHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

public final class TileEntityWoodchipper extends TileEntityRestraintDevice implements IGUIProvider {
    public static final int INPUT = 0, OUTPUT = 1;
    private static final int[] INPUT_SLOTS = {INPUT}, OUTPUT_SLOTS = {OUTPUT};
    private int hitPeriod = WoodchipperStage.ADULT_PERIOD;
    private static final String WOOD_CHIPS = "blockcrack_" + Block.getIdFromBlock(Blocks.planks) + "_0";
    private int progress;
    private int nextGrind, nextSpray, lastGrind;
    private WoodchipperAnimal animal;
    private static final String ANIMAL_CUT = "hbmWoodchipperCut";
    // Mob UUIDs differ between server and client in 1.7.10. Match the render target by runtime ID.
    private int processingEntityId = -1;
    private boolean firstGrindEmitted, processingStrike, finishedIntake;
    private float intake, intakeStep;
    private float previousIntake, clientIntake;
    private int ticksSinceSync;
    private ItemStack progressInput;
    private boolean powerConnectionsRegistered;
    private Values appliedSettings;

    private boolean spinning, cuttingWood, showParticles;
    private int displayedDuration = 20;
    private long displayedCapacity;
    private float previousAngle, angle;
    private AudioWrapper motor;
    private boolean motorLoaded;

    public TileEntityWoodchipper() { super(2); }

    @Override public Kind kind() { return Kind.WOODCHIPPER; }
    @Override public float yaw() { return -(getBlockMetadata() & 3) * 90F; }
    @Override protected Vec3 occupantAnchor() { return local(0, 1, -0.0625); }
    @Override public String getName() { return "container.woodchipper"; }
    @Override public int getInventoryStackLimit() { return 64; }
    @Override public int[] getAccessibleSlotsFromSide(int side) { return side == 1 ? INPUT_SLOTS : OUTPUT_SLOTS; }
    @Override public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return slot == INPUT && WoodchipperRecipes.getResult(stack) != null;
    }
    @Override public boolean canInsertItem(int slot, ItemStack stack, int side) { return side == 1 && isItemValidForSlot(slot, stack); }
    @Override public boolean canExtractItem(int slot, ItemStack stack, int side) { return side != 1 && slot == OUTPUT; }

    public static boolean entitiesEnabled() {
        return entitiesEnabled(WoodchipperConfig.settings);
    }

    private static boolean entitiesEnabled(Values settings) {
        return settings.enabled && settings.entities && RestraintConfig.deviceEnabled(Kind.WOODCHIPPER);
    }

    @Override protected boolean isOccupantCompatible(EntityLivingBase occupant) {
        Values settings = WoodchipperConfig.settings;
        return entitiesEnabled(settings) && Restraints.compatibleWithWoodchipper(occupant, settings.bosses)
                && occupant.ridingEntity == null && occupant.riddenByEntity == null
                && (!(occupant instanceof EntityPlayer) || settings.players);
    }

    @Override protected boolean canCapture(EntityLivingBase entity) {
        if(!super.canCapture(entity)) return false;
        Vec3 anchor = occupantAnchor();
        double halfWidth = entity.width / 2D;
        double feet = anchor.yCoord - entity.yOffset;
        AxisAlignedBB bounds = AxisAlignedBB.getBoundingBox(anchor.xCoord - halfWidth, feet, anchor.zCoord - halfWidth,
                anchor.xCoord + halfWidth, feet + entity.height, anchor.zCoord + halfWidth);
        return worldObj.checkChunksExist(MathHelper.floor_double(bounds.minX), MathHelper.floor_double(bounds.minY),
                MathHelper.floor_double(bounds.minZ), MathHelper.floor_double(bounds.maxX),
                MathHelper.floor_double(bounds.maxY), MathHelper.floor_double(bounds.maxZ))
                && bounds.maxY <= worldObj.getHeight() && worldObj.func_147461_a(bounds).isEmpty()
                && !worldObj.isAnyLiquid(bounds);
    }

    private boolean automaticIntakeReady(Values settings) {
        return !worldObj.isRemote && !isInvalid() && captive == null && !active && !locked && entitiesEnabled(settings)
                && settings.damage > 0F && energyQuanta >= settings.energyPerTick;
    }

    @Override protected boolean canCaptureUnrestrained(EntityLivingBase entity) {
        // Automatic intake is for mobs only. Players still need the explicit, PvP-checked interaction.
        return !(entity instanceof EntityPlayer) && !entity.isEntityInvulnerable() && automaticIntakeReady(WoodchipperConfig.settings)
                && MachineWoodchipper.touchesIntake(MachineWoodchipper.intakeBounds(xCoord, yCoord, zCoord, getBlockMetadata()), entity.boundingBox);
    }

    /** All contact paths share the same eligibility and exclusive ownership checks. */
    public boolean tryAutomaticIntake(EntityLivingBase entity) {
        if(!canCaptureUnrestrained(entity) || !capture(entity)) return false;
        rememberOperator(null);
        cycle = 0;
        prepareOccupant(entity);
        setActive(true);
        sync();
        return true;
    }

    @Override public void position(EntityLivingBase entity) {
        // Discard transient step and jump offsets before placing the body on the lip.
        entity.ySize = 0F;
        entity.setJumping(false);
        entity.moveForward = entity.moveStrafing = 0F;
        super.position(entity);
    }

    private void captureIntake(Values settings) {
        if(!automaticIntakeReady(settings)) return;
        AxisAlignedBB intake = MachineWoodchipper.intakeBounds(xCoord, yCoord, zCoord, getBlockMetadata());
        List<EntityLivingBase> nearby = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, intake);
        Vec3 anchor = occupantAnchor();
        // Prefer the closest contact, breaking equal distances by runtime ID for a stable choice.
        nearby.sort((a, b) -> {
            int distance = Double.compare(a.getDistanceSq(anchor.xCoord, anchor.yCoord, anchor.zCoord),
                    b.getDistanceSq(anchor.xCoord, anchor.yCoord, anchor.zCoord));
            return distance != 0 ? distance : Integer.compare(a.getEntityId(), b.getEntityId());
        });
        for(EntityLivingBase entity : nearby) if(tryAutomaticIntake(entity)) return;
    }

    @Override public boolean interact(EntityPlayer player) {
        if(worldObj.isRemote || !isUseableByPlayer(player) || Restraints.blocked(player)) return false;
        ItemStack held = player.getHeldItem();
        // Sneak-use a lead only to release an existing, stopped captive.
        if(player.isSneaking() && held != null && held.getItem() == Items.lead && captive != null) {
            if(active) Restraints.message(player, "woodchipper.stop_first");
            else if(!release(false)) Restraints.message(player, "restraint.no_exit");
            return true;
        }
        if(player.isSneaking() && held == null) {
            if(active) {
                setActive(false);
                sync();
            } else FMLNetworkHandler.openGui(player, MainRegistry.instance, 0, worldObj, xCoord, yCoord, zCoord);
            return true;
        }
        if(active) return true;

        EntityLivingBase candidate = captive == null ? findHopperOccupant(player) : occupant(true);
        if(candidate == null) {
            if(captive != null) Restraints.message(player, "woodchipper.occupant_unavailable");
            else {
                if(held == null) Restraints.message(player, "woodchipper.no_captive");
                FMLNetworkHandler.openGui(player, MainRegistry.instance, 0, worldObj, xCoord, yCoord, zCoord);
            }
            return true;
        }
        Values settings = WoodchipperConfig.settings;
        if(!settings.enabled) Restraints.message(player, "woodchipper.disabled");
        else if(!entitiesEnabled(settings)) Restraints.message(player, "woodchipper.entities_disabled");
        else if(!isOccupantCompatible(candidate)) Restraints.message(player, "woodchipper.ineligible");
        else if(!mayHurt(candidate, player)) Restraints.message(player, "woodchipper.pvp_denied");
        else if(energyQuanta < settings.energyPerTick)
            Restraints.message(player, "woodchipper.insufficient_power", energyQuanta, settings.energyPerTick);
        else if(captive == null && !capture(candidate)) Restraints.message(player, "woodchipper.hopper_blocked");
        else {
            rememberOperator(player);
            cycle = 0;
            setActive(true);
            sync();
        }
        return true;
    }

    /** Find a restrained entity on the hopper or within reach of its rim, without requiring a lead. */
    private EntityLivingBase findHopperOccupant(EntityPlayer player) {
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(xCoord - 1, yCoord, zCoord - 1,
                xCoord + 2, yCoord + 3, zCoord + 2);
        Vec3 anchor = occupantAnchor();
        EntityLivingBase nearest = null, eligible = null;
        double nearestDistance = Double.MAX_VALUE, eligibleDistance = Double.MAX_VALUE;
        List<EntityLivingBase> nearby = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        for(EntityLivingBase entity : nearby) {
            RestraintState state = RestraintState.get(entity);
            if(!entity.isEntityAlive() || entity == player || state.occupied()
                    || !(state.cuffs || state.jacket || state.incapacitated())) continue;
            double distance = entity.getDistanceSq(anchor.xCoord, anchor.yCoord, anchor.zCoord);
            if(distance < nearestDistance) {
                nearest = entity;
                nearestDistance = distance;
            }
            if(distance < eligibleDistance && isOccupantCompatible(entity) && mayHurt(entity, player)) {
                eligible = entity;
                eligibleDistance = distance;
            }
        }
        return eligible != null ? eligible : nearest;
    }

    @Override protected void setActive(boolean value) {
        if(active == value) return;
        super.setActive(value);
        if(!value) {
            intakeStep = 0F;
            cycle = 0;
            nextGrind = nextSpray = lastGrind = 0;
        }
        updateMotor(value, false);
    }

    @Override public void forget() {
        // Keep the finishing entity ID through the release sync, even with particles disabled.
        if(!processingStrike) resetIntake();
        super.forget();
        if(processingStrike) resetIntake();
    }

    private void resetIntake() {
        processingEntityId = -1;
        animal = null;
        finishedIntake = false;
        firstGrindEmitted = false;
        intake = intakeStep = previousIntake = clientIntake = 0F;
        ticksSinceSync = 0;
    }

    private static boolean mayHurt(EntityLivingBase occupant, EntityPlayer player) {
        if(!(occupant instanceof EntityPlayer)) return true;
        EntityPlayer target = (EntityPlayer) occupant;
        return player != null && !target.capabilities.disableDamage && target.canAttackPlayer(player);
    }

    private void prepareOccupant(EntityLivingBase occupant) {
        if(occupant == null || processingEntityId == occupant.getEntityId()) return;
        processingEntityId = occupant.getEntityId();
        animal = WoodchipperAnimal.of(occupant);
        if(animal != null) {
            // A released animal can be captured again, even by another machine.
            float cut = occupant.getEntityData().getFloat(ANIMAL_CUT);
            if(cut > intake && cut < 1F) intake = cut;
            if(occupant instanceof EntityBat) ((EntityBat) occupant).setIsBatHanging(false);
        }
        markNetworkDirty();
    }

    @Override public void updateEntity() {
        if(worldObj.isRemote) {
            updateClient();
            return;
        }
        if(!powerConnectionsRegistered) {
            // Storage blocks are also MK2 conductors, so the same endpoint registration works
            // for adjacent storage and cables. Direct providers can push through any face.
            for(ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                trySubscribe(worldObj, xCoord + side.offsetX, yCoord + side.offsetY, zCoord + side.offsetZ, side);
            }
            powerConnectionsRegistered = true;
        }

        Values settings = WoodchipperConfig.settings;
        if(appliedSettings != settings) {
            appliedSettings = settings;
            showParticles = settings.particles;
            markNetworkDirty();
            markPowerNetDirty();
        }

        captureIntake(settings);
        boolean worked = false, chipped = false;
        if(captive != null) {
            EntityLivingBase occupant = trackOccupant();
            prepareOccupant(occupant);
            if(!entitiesEnabled(settings) || occupant != null && !isOccupantCompatible(occupant)) release(true);
            else if(active) worked = processOccupant(occupant, settings);
        } else if(settings.enabled && slots[INPUT] != null && energyQuanta >= settings.energyPerTick) {
            chipped = processMaterial(settings);
            worked = chipped;
        }
        if(progress > 0 && !sameInput(slots[INPUT], progressInput)) clearProgress();
        updateMotor(worked, chipped);
        if((worldObj.getTotalWorldTime() & 3L) == 0L || worked && !chipped && cycle == lastGrind)
            networkPackNTIfDirty(64, spinning);
    }

    private boolean processOccupant(EntityLivingBase occupant, Values settings) {
        if(occupant == null
                || occupant instanceof EntityPlayer && !mayHurt(occupant, operator == null ? null : worldObj.func_152378_a(operator))) {
            setActive(false);
            return false;
        }
        if(energyQuanta < settings.energyPerTick) return false;
        setStoredEnergyQuanta(energyQuanta - settings.energyPerTick);
        if(++cycle == 1) {
            // Keep the strike clock stable if the villager grows up during a cycle.
            hitPeriod = animal != null ? animal.period(occupant)
                    : occupant instanceof EntityVillager && occupant.isChild() ? WoodchipperStage.BABY_PERIOD : WoodchipperStage.ADULT_PERIOD;
            // A resumed baby intake has already made contact, even after a chunk reload.
            if(animal == null && hitPeriod == WoodchipperStage.BABY_PERIOD && intake > 0F) firstGrindEmitted = true;
            nextGrind = grindTick(4);
            nextSpray = 1;
            lastGrind = 0;
            // Recalculate the remaining travel at each strike. Damage can change during processing.
            if((animal != null || occupant instanceof EntityVillager) && settings.damage > 0F) {
                float hits = Math.max(1F, MathHelper.ceiling_float_int(occupant.getHealth() / settings.damage));
                intakeStep = (1F - intake) / (hits * hitPeriod);
            } else intakeStep = 0F;
        }
        boolean baby = animal == null && hitPeriod == WoodchipperStage.BABY_PERIOD;
        boolean cut = cycle < hitPeriod && intakeStep > 0F && advanceIntake(occupant, settings);
        // A stage burst already supplies the spray and crunch on a coincident grind tick.
        boolean burst = settings.particles && (!baby || intakeStep > 0F && !cut);
        if(cycle == hitPeriod) {
            cycle = lastGrind = 0;
            // An accepted death emits its own cue and releases the captive synchronously.
            float health = occupant.getHealth();
            if(settings.damage > 0F && strike(occupant, settings.damage)) {
                if(occupant instanceof EntityVillager && occupant.dead && !owns(occupant)) {
                    // Native death, drops and execution credit have finished. Skip the standing corpse animation.
                    occupant.setDead();
                } else if(owns(occupant)) {
                    cut = occupant.getHealth() < health && intakeStep > 0F && advanceIntake(occupant, settings);
                    if(settings.particles && !(baby && cut)) emitExecutionEffect(Cue.CHIPPER_HIT, occupant, outlet(0));
                }
            }
            // A resisted strike must leave a visible occupant, even after repeated attempts.
            if(occupant.getHealth() >= health) intakeStep = 0F;
        } else if(cycle == nextGrind) {
            boolean first = lastGrind == 0;
            lastGrind = cycle;
            nextGrind = first ? grindTick(12) : hitPeriod;
            nextSpray = cycle + 2;
            playMachineSound("hbm:block.woodchipperGrind", 1.15F, 0.85F);
            if(!cut || !baby && animal == null) playMachineSound("hbm:block.woodchipperCrunch", 0.85F, 0.95F);
            if(animal != null && intakeStep > 0F && (first || hitPeriod >= 20 && worldObj.rand.nextBoolean())) {
                String voice = WoodchipperAnimal.distress(occupant);
                if(voice != null) {
                    float pitch = (occupant.isChild() ? 1.35F : 1F) + (1F - WoodchipperAnimal.size(occupant)) * 0.18F;
                    pitch += worldObj.rand.nextFloat() * 0.16F;
                    playMachineSound(voice, 1.15F + worldObj.rand.nextFloat() * 0.25F, pitch);
                }
            }
            if(first && occupant instanceof EntityVillager) playMachineSound("mob.villager.hit", 1.1F, 1.16F);
            if(burst) {
                boolean firstBurst = first && !firstGrindEmitted;
                if(firstBurst) firstGrindEmitted = true;
                emitExecutionEffect(firstBurst ? Cue.CHIPPER_FIRST_GRIND : Cue.CHIPPER_GRIND, occupant, outlet(0));
            }
        } else if(burst && cycle >= nextSpray) {
            nextSpray = cycle + 2 + worldObj.rand.nextInt(3);
            emitExecutionEffect(Cue.CHIPPER_SPRAY, occupant, outlet(0));
        }
        return active;
    }

    private int grindTick(int start) {
        return Math.round((start + worldObj.rand.nextInt(4)) * hitPeriod / (float) WoodchipperStage.ADULT_PERIOD);
    }

    private boolean advanceIntake(EntityLivingBase occupant, Values settings) {
        // Keep the crown above the lip until the death hook accepts the final strike.
        float target = Math.min(1F - intakeStep, intake + intakeStep);
        WoodchipperStage next = nextStage(intake);
        boolean cut = next != WoodchipperStage.HEAD && target >= stageDepth(next);
        if(cut) {
            intake = stageDepth(next);
            if(animal != null) occupant.getEntityData().setFloat(ANIMAL_CUT, intake);
            // Publish the cut before its burst, even between the regular four-tick updates.
            networkPackNTIfDirty(64);
            emitStage(next, occupant, settings);
        }
        intake = target;
        return cut;
    }

    private WoodchipperStage nextStage(float depth) {
        return animal == null ? WoodchipperStage.next(depth) : animal.next(depth);
    }

    private float stageDepth(WoodchipperStage stage) {
        return animal == null ? stage.depth : animal.depth(stage);
    }

    private void emitStage(WoodchipperStage stage, EntityLivingBase occupant, Values settings) {
        if(occupant instanceof EntityVillager) ejectFlesh((EntityVillager) occupant, stage);
        playMachineSound("hbm:block.woodchipperCrunch", 1F, 1.1F - stage.ordinal() * 0.08F);
        if(settings.particles) emitExecutionEffect(stage.cue, occupant, outlet(0));
    }

    private void ejectFlesh(EntityVillager villager, WoodchipperStage stage) {
        Vec3 mouth = outlet(0);
        Vec3 forward = mouth.subtract(local(0, 0.34, 0)).normalize();
        VillagerFlesh.eject(villager, stage, mouth.addVector(forward.xCoord * 0.18, 0, forward.zCoord * 0.18), forward);
    }

    private boolean strike(EntityLivingBase occupant, float damage) {
        processingStrike = true;
        try {
            return executionHit(occupant, Restraints.BLADE, damage);
        } finally {
            processingStrike = false;
        }
    }

    @Override public void bladeDeathEffect(EntityLivingBase occupant) {
        // The accepted death completes intake. Send the skin data before the death handler forgets the captive.
        if(active && processingStrike && animal != null) {
            // Native animal loot and equipment remain owned by the normal death hook.
            finishedIntake = true;
            intake = 1F;
            emitStage(WoodchipperStage.HEAD, occupant, WoodchipperConfig.settings);
        } else if(active && processingStrike && occupant instanceof EntityVillager) {
            finishedIntake = true;
            if(WoodchipperStage.ARMS.reached(intake)) {
                intake = WoodchipperStage.HEAD.depth;
                emitStage(WoodchipperStage.HEAD, occupant, WoodchipperConfig.settings);
            } else ejectFlesh((EntityVillager) occupant, WoodchipperStage.HEAD);
        } else if(active && WoodchipperConfig.settings.particles) {
            emitExecutionEffect(processingStrike ? Cue.CHIPPER_EJECT : Cue.CHIPPER_DEATH, occupant, outlet(0));
        }
    }

    private Vec3 outlet(double sideways) { return local(sideways, 0.34, 0.51); }

    private boolean processMaterial(Values settings) {
        ItemStack input = slots[INPUT];
        ItemStack output = slots[OUTPUT];
        if(output != null && output.stackSize >= output.getMaxStackSize()) return false;
        ItemStack result = WoodchipperRecipes.getResult(input);
        if(result == null || output != null && (!sameInput(output, result) || output.stackSize > output.getMaxStackSize() - result.stackSize)
                || isMaterialPausedByRedstone()) return false;
        if(!sameInput(input, progressInput)) {
            progress = 0;
            progressInput = input.copy();
            progressInput.stackSize = 1;
        }
        setStoredEnergyQuanta(energyQuanta - settings.energyPerTick);
        if(++progress >= settings.durationTicks) {
            decrStackSize(INPUT, 1);
            if(output == null) setInventorySlotContents(OUTPUT, result.copy());
            else output.stackSize += result.stackSize;
            clearProgress();
            playMachineSound("hbm:block.crateBreak", 0.45F);
        }
        return true;
    }

    private void clearProgress() {
        progress = 0;
        progressInput = null;
        markChanged();
        markNetworkDirty();
    }

    private static boolean sameInput(ItemStack a, ItemStack b) {
        return a != null && b != null && a.isItemEqual(b) && ItemStack.areItemStackTagsEqual(a, b);
    }

    private boolean isMaterialPausedByRedstone() {
        if(worldObj.checkChunksExist(xCoord - 2, yCoord, zCoord - 2, xCoord + 2, yCoord, zCoord + 2))
            return worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord);
        for(ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            int x = xCoord + side.offsetX, y = yCoord + side.offsetY, z = zCoord + side.offsetZ;
            if(!worldObj.blockExists(x, y, z)) continue;
            Block block = worldObj.getBlock(x, y, z);
            if(!block.shouldCheckWeakPower(worldObj, x, y, z, side.ordinal())) {
                if(block.isProvidingWeakPower(worldObj, x, y, z, side.ordinal()) > 0) return true;
                continue;
            }
            for(ForgeDirection source : ForgeDirection.VALID_DIRECTIONS) {
                int sx = x + source.offsetX, sy = y + source.offsetY, sz = z + source.offsetZ;
                if(worldObj.blockExists(sx, sy, sz) && worldObj.isBlockProvidingPowerTo(sx, sy, sz, source.ordinal()) > 0) return true;
            }
        }
        return false;
    }

    private void updateMotor(boolean running, boolean material) {
        if(spinning == running && cuttingWood == material) return;
        if(spinning != running) playMachineSound(running ? "hbm:block.woodchipperStart" : "hbm:block.reactorStop",
                running ? 1.1F : 0.85F, running ? 0.88F : 1.1F);
        spinning = running;
        cuttingWood = material;
        markNetworkDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    private void playMachineSound(String sound, float volume) {
        playMachineSound(sound, volume, 1F);
    }

    private void playMachineSound(String sound, float volume, float pitch) {
        worldObj.playSoundEffect(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D, sound, getVolume(volume),
                pitch + (worldObj.rand.nextFloat() - 0.5F) * 0.12F);
    }

    @SideOnly(Side.CLIENT)
    private void updateClient() {
        previousIntake = clientIntake;
        if(processingOccupant() && animal == null) {
            Entity entity = worldObj.getEntityByID(processingEntityId);
            if(entity instanceof EntityLivingBase) animal = WoodchipperAnimal.of((EntityLivingBase) entity);
        }
        if(processingOccupant() && intakeStep > 0F && intake < 1F) {
            // Follow the powered clock between four-tick updates, even when the rotor cycle wraps.
            // Prediction may approach the next cut, but only a server update can cross it.
            float limit = Math.nextDown(stageDepth(nextStage(intake)));
            float target = Math.min(limit, intake + Math.min(4, ++ticksSinceSync) * intakeStep);
            clientIntake += MathHelper.clamp_float(target - clientIntake, 0F, 1.5F * intakeStep);
        }
        previousAngle = angle;
        if(!spinning) {
            stopMotor();
            return;
        }
        angle += 24F;
        if(angle >= 360F) { angle -= 360F; previousAngle -= 360F; }
        boolean loaded = processingOccupant();
        float strain = loaded ? grindImpulse(0F) : 0F;
        float pitch = (loaded ? 0.82F : 1.04F) - strain * 0.15F + (worldObj.rand.nextFloat() - 0.5F) * 0.05F;
        float volume = getVolume(loaded ? (animal == null ? 1F : 0.78F) : 0.72F);
        if(motor == null || motorLoaded != loaded || worldObj.getTotalWorldTime() % 20 == 0 && !motor.isPlaying()) {
            stopMotor();
            motorLoaded = loaded;
            String loop = loaded ? "hbm:block.woodchipperMotor" : "hbm:block.centrifugeOperate";
            motor = MainRegistry.proxy.getLoopedSound(loop, xCoord + 0.5F, yCoord + 0.5F, zCoord + 0.5F,
                    volume, 24F, pitch, 4);
            motor.updatePitch(pitch);
            motor.startSound();
        }
        motor.keepAlive();
        motor.updateVolume(volume);
        motor.updatePitch(pitch);
        if(cuttingWood && showParticles && worldObj.getTotalWorldTime() % 4L == 0L) {
            Vec3 outlet = outlet((worldObj.rand.nextFloat() - 0.5F) * 0.25F);
            ForgeDirection front = MachineWoodchipper.front(getBlockMetadata());
            worldObj.spawnParticle(WOOD_CHIPS, outlet.xCoord, outlet.yCoord, outlet.zCoord, front.offsetX * 0.14, 0.06, front.offsetZ * 0.14);
        }
    }

    @SideOnly(Side.CLIENT)
    public float rotorAngle(float partial) { return spinning ? previousAngle + (angle - previousAngle) * partial : angle; }

    private boolean processingOccupant() { return active && spinning && captive != null; }

    public boolean processingOccupant(EntityLivingBase entity) {
        return processingOccupant() && processingEntityId == entity.getEntityId();
    }

    public boolean holdsIntake(EntityLivingBase entity) {
        return captive != null && processingEntityId == entity.getEntityId();
    }

    @SideOnly(Side.CLIENT)
    public boolean holdsVillager(EntityVillager entity) {
        return holdsIntake(entity);
    }

    @SideOnly(Side.CLIENT)
    public float intakeFraction(float partial) {
        return previousIntake + (clientIntake - previousIntake) * partial;
    }

    @SideOnly(Side.CLIENT)
    public float grindImpulse(float partial) {
        float elapsed = animationCycle(partial) - lastGrind;
        return MathHelper.clamp_float(1F - elapsed / 5F, 0F, 1F);
    }

    private void stopMotor() {
        if(motor != null) { motor.stopSound(); motor = null; }
    }
    @Override public void destroy() {
        super.destroy();
        updateMotor(false, false);
    }
    @Override public void invalidate() {
        stopMotor();
        powerConnectionsRegistered = false;
        super.invalidate();
    }
    @Override public void onChunkUnload() {
        stopMotor();
        powerConnectionsRegistered = false;
        active = spinning = cuttingWood = false;
        if(worldObj.isRemote) resetIntake();
        else {
            processingEntityId = -1;
            intakeStep = 0F;
        }
        operator = null;
        cycle = 0;
        super.onChunkUnload();
    }

    @Override public boolean canConnect(ForgeDirection side) {
        return side != ForgeDirection.UNKNOWN;
    }
    @Override public long getEnergyCapacityQuanta() { return WoodchipperConfig.settings.energyPerTick * 100L; }
    @Override public long getMaxInputQuantaPerTick() {
        Values settings = WoodchipperConfig.settings;
        return settings.enabled ? settings.energyPerTick * 2L : 0L;
    }
    @Override public void setStoredEnergyQuanta(long value) {
        value = Math.max(0L, value);
        if(energyQuanta == value) return;
        energyQuanta = value;
        if(worldObj != null) markChanged();
        markNetworkDirty();
        markPowerNetDirty();
    }

    @Override public void serialize(ByteBuf buffer) {
        super.serialize(buffer);
        buffer.writeInt(progress);
        buffer.writeInt(WoodchipperConfig.settings.durationTicks);
        buffer.writeLong(getEnergyCapacityQuanta());
        buffer.writeBoolean(spinning);
        buffer.writeBoolean(cuttingWood);
        buffer.writeBoolean(showParticles);
        buffer.writeInt(lastGrind);
        buffer.writeInt(captive != null || finishedIntake ? processingEntityId : -1);
        buffer.writeFloat(intake);
        buffer.writeFloat(intakeStep);
    }

    @Override public void deserialize(ByteBuf buffer) {
        super.deserialize(buffer);
        progress = buffer.readInt();
        displayedDuration = buffer.readInt();
        displayedCapacity = buffer.readLong();
        spinning = buffer.readBoolean();
        cuttingWood = buffer.readBoolean();
        showParticles = buffer.readBoolean();
        lastGrind = buffer.readInt();
        int previousId = processingEntityId;
        processingEntityId = buffer.isReadable(4) ? buffer.readInt() : -1;
        if(captive == null && processingEntityId >= 0 && worldObj != null) {
            // Hide the finished model while the native death and removal packets catch up.
            Entity entity = worldObj.getEntityByID(processingEntityId);
            if(entity instanceof EntityLivingBase) RestraintState.get((EntityLivingBase) entity).processedByWoodchipper = true;
            processingEntityId = -1;
        }
        if(previousId != processingEntityId || animal == null) {
            Entity entity = worldObj == null || processingEntityId < 0 ? null : worldObj.getEntityByID(processingEntityId);
            animal = entity instanceof EntityLivingBase ? WoodchipperAnimal.of((EntityLivingBase) entity) : null;
        }
        float previousDepth = intake;
        intake = buffer.isReadable(8) ? buffer.readFloat() : 0F;
        intakeStep = buffer.isReadable(4) ? buffer.readFloat() : 0F;
        ticksSinceSync = 0;
        if(previousId != processingEntityId || !spinning) previousIntake = clientIntake = intake;
        else if(nextStage(previousDepth) != nextStage(intake)) {
            // A delayed packet must hide the processed section in the same frame as its ejection.
            previousIntake = clientIntake = intake;
        }
        if(!spinning) stopMotor();
    }

    @Override public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("progress", progress);
        if(captive != null && intake > 0F) tag.setFloat(animal == null ? "villagerIntake" : "animalIntake", intake);
        if(progressInput != null) tag.setTag("progressInput", progressInput.writeToNBT(new NBTTagCompound()));
    }
    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        active = false;
        resetIntake();
        float savedIntake = tag.getFloat(tag.hasKey("animalIntake") ? "animalIntake" : "villagerIntake");
        if(captive != null && Float.isFinite(savedIntake))
            intake = MathHelper.clamp_float(savedIntake, 0F, Math.nextDown(1F));
        operator = null;
        cycle = 0;
        progress = Math.max(0, Math.min(1199, tag.getInteger("progress")));
        progressInput = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("progressInput"));
        if(!sameInput(slots[INPUT], progressInput)) { progress = 0; progressInput = null; }
    }

    public int displayedProgress() { return progress; }
    public int displayedDuration() { return displayedDuration; }
    public long displayedCapacity() { return displayedCapacity; }
    public boolean cuttingWood() { return cuttingWood; }
    public boolean awaitingPower() { return active && !spinning; }

    @Override public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord, yCoord, zCoord, xCoord + 1, yCoord + 1, zCoord + 1);
    }
    @Override public Container provideContainer(int id, EntityPlayer player, World world, int x, int y, int z) {
        return new ContainerWoodchipper(player.inventory, this);
    }
    @Override @SideOnly(Side.CLIENT)
    public Object provideGUI(int id, EntityPlayer player, World world, int x, int y, int z) {
        return new GUIWoodchipper(player.inventory, this);
    }
}
