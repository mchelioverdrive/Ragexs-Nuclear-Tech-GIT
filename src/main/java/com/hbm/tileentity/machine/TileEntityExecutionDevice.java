package com.hbm.tileentity.machine;

import api.hbm.tile.IProcessHeatReceiver;
import api.hbm.tile.IProcessHeatSource;
import com.hbm.blocks.machine.BlockRestraintDevice.Kind;
import com.hbm.config.RestraintConfig;
import com.hbm.handler.GeminiCaptures;
import com.hbm.handler.restraint.ExecutionDeviceEffects.Cue;
import com.hbm.handler.restraint.Restraints;
import com.hbm.inventory.FluidContainer;
import com.hbm.inventory.FluidContainerRegistry;
import com.hbm.inventory.fluid.FluidContactHazards;
import com.hbm.inventory.fluid.FluidType;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.fluid.tank.FluidTank;
import com.hbm.inventory.fluid.trait.FT_Corrosive;
import com.hbm.realsim.ProcessMachine;
import com.hbm.realsim.SteamLedger;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/** Additional devices using the original restraint owner and activation protocol. */
public final class TileEntityExecutionDevice extends TileEntityRestraintDevice implements IProcessHeatReceiver {
    private static final int WEIGHT_LIMIT = 6;
    private static final int IMPACT_TICK = 12;
    private static final int END_TICK = 36;
    private static final DamageSource CAULDRON = new DamageSource("rntCauldron");
    private static final Map<Kind, DamageSource> DAMAGE = new EnumMap<>(Kind.class);
    static {
        DAMAGE.put(Kind.IRON_MAIDEN, new DamageSource("rntIronMaiden"));
        DAMAGE.put(Kind.STONE_PRESS, new DamageSource("rntStonePress"));
        DAMAGE.put(Kind.CRUCIFIXION, new DamageSource("rntCrucifixion"));
        DAMAGE.put(Kind.HEAD_CRUSHER, new DamageSource("rntHeadCrusher"));
        DAMAGE.put(Kind.WAIST_CHOP, new DamageSource("rntWaistChop").setDamageBypassesArmor());
        DAMAGE.put(Kind.SAWING, new DamageSource("rntSawing").setDamageBypassesArmor());
        DAMAGE.put(Kind.IMPALEMENT, new DamageSource("rntImpalement"));
        DAMAGE.put(Kind.BREAKING_WHEEL, new DamageSource("rntBreakingWheel"));
    }

    private static final long WATER_HEAT_QUANTA = SteamLedger.ceilDiv(
            SteamLedger.State.ORDINARY.sensibleJPerKg * 1000L, SteamLedger.MICROJ_PER_QUANTUM);
    private FluidTank bath;
    private int clientWeights;
    private boolean horizontalWheel;
    private UUID operator;

    public FluidTank bath() {
        if(bath == null) bath = new FluidTank(Fluids.NONE, 1000).withDefaultCapacity();
        return bath;
    }

    public float surfaceHeight() {
        return (8F + 16F * bath().getFill() / bath().getMaxFill()) / 16F;
    }

    public int weights() { return worldObj.isRemote ? clientWeights : slots[0] == null ? 0 : slots[0].stackSize; }
    public boolean isWheelHorizontal() { return horizontalWheel; }
    public boolean hidesOccupant() {
        return kind() == Kind.POENA_CULLEI || kind() == Kind.IRON_MAIDEN && locked && hatch < 0.02F;
    }

    @Override public boolean isBladeDamage(DamageSource source) { return kind().isBlade() && source == DAMAGE.get(kind()); }

    @Override protected boolean isOccupantCompatible(EntityLivingBase entity) {
        if(!super.isOccupantCompatible(entity) || entity.isEntityInvulnerable() || !entity.canAttackWithItem() || !GeminiCaptures.available(entity)
                || entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.disableDamage) return false;
        return (kind() != Kind.IRON_MAIDEN || entity.height <= 2.4F)
                && (kind() != Kind.ISHIKOZUME || entity.width <= 0.625F && entity.height >= 1.55F);
    }

    @Override protected boolean mayActivateOn(EntityLivingBase entity, EntityPlayer player) {
        return !(entity instanceof EntityPlayer) || player != null && ((EntityPlayer) entity).canAttackPlayer(player);
    }

    @Override protected void rememberOperator(EntityPlayer player) { operator = player.getUniqueID(); }

    @Override protected void setActive(boolean value) {
        super.setActive(value);
        if(!value) operator = null;
    }

    @Override protected Vec3 occupantAnchor() {
        switch(kind()) {
            case IRON_MAIDEN: return local(0, 0.19, -0.03);
            case STONE_PRESS: case WAIST_CHOP: case SAWING: return local(0, 0.66, 0);
            case BOILING_CAULDRON: return local(0, 0.44, 0);
            case ROMAN_CANDLE: return local(0, 0.25, 0.18);
            case CRUCIFIXION: return local(0, 1.91 - captiveHeight * 0.74, 0.10);
            case IMMUREMENT: case POENA_CULLEI: return local(0, 0.19, 0);
            case HEAD_CRUSHER: return local(0, 0.19, 0.07);
            case IMPALEMENT: return local(0, 0.46, 0.12);
            case BREAKING_WHEEL: return horizontalWheel ? local(0, 0.55, 0.25) : local(0, 1.25 - captiveHeight * 0.48, 0.19);
            case ISHIKOZUME: return local(0, 0.44 - captiveHeight, 0);
            default: return super.occupantAnchor();
        }
    }

    @Override public boolean interact(EntityPlayer player) {
        if(kind().isHanging()) return super.interact(player);
        if(worldObj.isRemote || !isUseableByPlayer(player) || Restraints.blocked(player)) return false;
        if(!RestraintConfig.deviceEnabled(kind())) {
            Restraints.message(player, "restraint.disabled");
            return true;
        }

        ItemStack held = player.getHeldItem();
        if(held != null) {
            cancelConfirmation();
            if(held.getItem() == Items.lead && captive == null) {
                if(!tryCaptureEscorted(player)) Restraints.message(player, "restraint.no_captive");
            } else if(kind() == Kind.STONE_PRESS && adjustWeights(player, held)) {
                sound("step.stone", 0.65F);
                sync();
            } else if(kind() == Kind.BOILING_CAULDRON && !active && transferFluid(player, held)) {
                sound("game.neutral.swim", 0.6F);
                sync();
            } else if(kind() == Kind.ROMAN_CANDLE && ignite(player, held)) {
                sync();
            } else showControls(player);
            return true;
        }

        if(!player.isSneaking()) {
            cancelConfirmation();
            if(kind() == Kind.IRON_MAIDEN && locked) {
                setActive(false);
                locked = false;
                sound("hbm:block.openDoor", 0.7F);
                sync();
            } else if(captive != null && !active) {
                if(!release(false)) Restraints.message(player, "restraint.no_exit");
            } else if(captive != null || !tryCaptureEscorted(player)) showControls(player);
            return true;
        }

        if(kind() == Kind.BREAKING_WHEEL && captive == null && !active) {
            horizontalWheel = !horizontalWheel;
            sound("step.wood", 0.75F);
            sync();
        } else if(active && !kind().isMechanical()) {
            setActive(false);
            sync();
        } else if(isManual() && !active) {
            EntityLivingBase entity = occupant(true);
            if(entity == null || !mayActivateOn(entity, player) || !ready()) showControls(player);
            else if(confirmActivation(player)) activate(player);
        } else showControls(player);
        return true;
    }

    private boolean isManual() { return DAMAGE.containsKey(kind()) || kind() == Kind.BOILING_CAULDRON; }

    private boolean ready() {
        if(kind() == Kind.STONE_PRESS) return weights() > 0;
        if(kind() == Kind.BOILING_CAULDRON) return bath().getFill() > 0;
        return true;
    }

    private void activate(EntityPlayer player) {
        rememberOperator(player);
        cycle = 0;
        if(kind() == Kind.IRON_MAIDEN) {
            locked = true;
            sound("hbm:block.closeDoor", 0.7F);
        } else if(kind().isMechanical()) sound("hbm:block.pressOperate", 0.7F);
        else sound("hbm:door.lever", 0.6F);
        setActive(true);
        sync();
    }

    private boolean ignite(EntityPlayer player, ItemStack held) {
        Item item = held.getItem();
        if(active || item != Items.flint_and_steel && item != Items.fire_charge) return false;
        EntityLivingBase entity = occupant(true);
        if(entity == null || !mayActivateOn(entity, player) || entity.isWet()) return false;
        if(RestraintConfig.deviceDamage(kind()) <= 0) return false;
        if(!player.capabilities.isCreativeMode) {
            if(item == Items.flint_and_steel) held.damageItem(1, player);
            else Restraints.consume(player, held);
        }
        cycle = 0;
        rememberOperator(player);
        setActive(true);
        sound("fire.ignite", 1F);
        return true;
    }

    private boolean adjustWeights(EntityPlayer player, ItemStack held) {
        if(held.getItem() instanceof ItemPickaxe && weights() > 0) {
            Restraints.give(player, decrStackSize(0, 1));
            if(weights() == 0) setActive(false);
            return true;
        }
        if(held.getItem() != Item.getItemFromBlock(Blocks.cobblestone) || weights() >= WEIGHT_LIMIT) return false;
        if(slots[0] == null) slots[0] = new ItemStack(Blocks.cobblestone);
        else ++slots[0].stackSize;
        Restraints.consume(player, held);
        return true;
    }

    private boolean transferFluid(EntityPlayer player, ItemStack held) {
        FluidTank tank = bath();
        FluidContainer input = FluidContainerRegistry.filledDescriptor(held);
        ItemStack unit = held.copy();
        unit.stackSize = 1;
        // Unstamped vanilla buckets use the current registered charge in this new vessel.
        if(unit.getItem() == Items.water_bucket && (!unit.hasTagCompound() || !unit.getTagCompound().hasKey(FluidContainerRegistry.AMOUNT_KEY)))
            FluidContainerRegistry.newFilledStack(unit);
        ItemStack[] transfer = {unit, null};
        if(input != null && supported(input.type)) {
            if(tank.getFill() == 0) tank.setTankType(input.type);
            if(tank.getTankType() != input.type || !tank.loadTank(0, 1, transfer)) return false;
        } else if(tank.getFill() <= 0 || FluidContainerRegistry.getContainer(tank.getTankType(), held) == null
                || !tank.unloadTank(0, 1, transfer)) return false;
        Restraints.consume(player, held);
        if(transfer[1] != null) Restraints.give(player, transfer[1].copy());
        return true;
    }

    private static boolean supported(FluidType type) {
        return isWater(type) || type == Fluids.LAVA || type == Fluids.BALEFIRE || type == Fluids.SULFURIC_ACID;
    }

    private static boolean isWater(FluidType type) { return type == Fluids.FRESH_WATER || type == Fluids.SALT_WATER; }

    @Override public IProcessHeatSource getProcessHeatSource() {
        return kind() == Kind.BOILING_CAULDRON ? ProcessMachine.heaterBelow(this, xCoord, yCoord, zCoord) : null;
    }

    private void fluidExposure(EntityLivingBase entity) {
        FluidType fluid = bath().getTankType();
        int heat = fluid.temperature;
        if(isWater(fluid)) {
            IProcessHeatSource source = getProcessHeatSource();
            long tick = worldObj.getTotalWorldTime();
            if(source != null && SteamLedger.canHeat(SteamLedger.State.ORDINARY, source.getProcessTemperatureC(), 0)
                    && source.getAvailableProcessHeatQuanta(tick) >= WATER_HEAT_QUANTA
                    && source.drawProcessHeatQuanta(tick, WATER_HEAT_QUANTA) == WATER_HEAT_QUANTA) {
                heat = SteamLedger.State.ORDINARY.temperatureC;
            }
        }
        if(heat >= SteamLedger.State.ORDINARY.temperatureC) {
            emitExecutionEffect(Cue.CAULDRON_STEAM, entity, local(0, surfaceHeight(), 0));
            if(cycle % 40 == 0) sound("liquid.lavapop", 0.55F);
        }
        float multiplier = RestraintConfig.deviceDamage(kind());
        float corrosion = FluidContactHazards.corrosion(fluid.getTrait(FT_Corrosive.class));
        // A single hit per exposure keeps vanilla hurt resistance and event cancellation in charge.
        float damage = Math.max(FluidContactHazards.scalding(heat), corrosion) * multiplier;
        if(damage > 0 && entity.attackEntityFrom(CAULDRON, damage) && entity.isEntityAlive()
                && FluidContactHazards.ignites(heat)) entity.setFire(2);
    }

    private void showControls(EntityPlayer player) { Restraints.message(player, "tile." + kind().registryName + ".desc"); }

    private void exhaustIfEnclosed(EntityPlayer player) {
        int headY = yCoord + 1;
        if(worldObj.checkChunksExist(xCoord - 1, headY, zCoord - 1, xCoord + 1, headY + 1, zCoord + 1)
                && worldObj.isBlockNormalCubeDefault(xCoord + 1, headY, zCoord, false)
                && worldObj.isBlockNormalCubeDefault(xCoord - 1, headY, zCoord, false)
                && worldObj.isBlockNormalCubeDefault(xCoord, headY, zCoord + 1, false)
                && worldObj.isBlockNormalCubeDefault(xCoord, headY, zCoord - 1, false)
                && worldObj.isBlockNormalCubeDefault(xCoord, headY + 1, zCoord, false)) player.addExhaustion(1F);
    }

    @Override protected EntityLivingBase updateOccupant() {
        EntityLivingBase entity = trackOccupant();
        if(entity != null && !isOccupantCompatible(entity)) { release(true); return null; }
        if(active && entity instanceof EntityPlayer && !mayActivateOn(entity, operator == null ? null : worldObj.func_152378_a(operator))) {
            setActive(false);
        }
        return entity;
    }

    @Override public void updateEntity() {
        if(worldObj.isRemote) { super.updateEntity(); return; }
        if(!RestraintConfig.deviceEnabled(kind())) {
            if(active || locked || captive != null) { locked = false; setActive(false); release(true); }
            return;
        }
        if(captive == null && !active) { networkPackNTIfDirty(64, false); return; }

        if(kind().isHanging()) { super.updateEntity(); return; }
        EntityLivingBase entity = updateOccupant();
        if(kind() == Kind.IMMUREMENT && entity instanceof EntityPlayer && worldObj.getTotalWorldTime() % 20 == 0)
            exhaustIfEnclosed((EntityPlayer) entity);
        if(active && (entity != null || captive == null)) {
            ++cycle;
            if(kind().isMechanical()) {
                if(cycle == IMPACT_TICK && entity != null) {
                    sound("random.anvil_land", 0.5F);
                    damage(entity, 1);
                }
                if(cycle >= END_TICK) setActive(false);
            } else if(entity != null && kind() == Kind.ROMAN_CANDLE) {
                if(entity.isWet()) { setActive(false); sound("random.fizz", 0.6F); }
                else {
                    if((cycle - 1) % 20 == 0) entity.setFire(Math.round(RestraintConfig.deviceDamage(kind())));
                    if(cycle % 8 == 1) emitExecutionEffect(Cue.STAKE_FIRE, entity, local(0, 0.33, 0));
                    if(cycle % 40 == 1) sound("fire.fire", 0.45F);
                }
            } else if(entity != null && cycle % 20 == 0) {
                if(kind() == Kind.BOILING_CAULDRON && bath().getFill() > 0) fluidExposure(entity);
                else if(kind() == Kind.STONE_PRESS) damage(entity, weights());
                else damage(entity, 1);
            }
            markChanged();
        }
        networkPackNTIfDirty(64, false);
    }

    private void damage(EntityLivingBase entity, int scale) {
        DamageSource source = DAMAGE.get(kind());
        float amount = RestraintConfig.deviceDamage(kind()) * scale;
        if(source != null && amount > 0) entity.attackEntityFrom(source, amount);
    }

    @Override public void serialize(ByteBuf buffer) {
        super.serialize(buffer);
        switch(kind()) {
            case STONE_PRESS: buffer.writeByte(weights()); break;
            case BREAKING_WHEEL: buffer.writeBoolean(horizontalWheel); buffer.writeFloat(captiveHeight); break;
            case BOILING_CAULDRON: bath().serialize(buffer); break;
            default: break;
        }
    }

    @Override public void deserialize(ByteBuf buffer) {
        super.deserialize(buffer);
        switch(kind()) {
            case STONE_PRESS: clientWeights = Math.min(WEIGHT_LIMIT, buffer.readUnsignedByte()); break;
            case BREAKING_WHEEL: horizontalWheel = buffer.readBoolean(); captiveHeight = buffer.readFloat(); break;
            case BOILING_CAULDRON: bath().deserialize(buffer); break;
            default: break;
        }
    }

    @Override public void writeToNBT(NBTTagCompound data) {
        super.writeToNBT(data);
        if(bath != null) bath.writeToNBT(data, "executionBath");
        if(horizontalWheel) data.setBoolean("executionWheelHorizontal", true);
        if(operator != null) data.setString("executionOperator", operator.toString());
    }

    @Override public void readFromNBT(NBTTagCompound data) {
        super.readFromNBT(data);
        if(data.hasKey("executionBath")) {
            bath().readFromNBT(data, "executionBath");
            bath().setFill(supported(bath().getTankType()) ? MathHelper.clamp_int(bath().getFill(), 0, bath().getMaxFill()) : 0);
        }
        horizontalWheel = data.getBoolean("executionWheelHorizontal");
        operator = com.hbm.handler.restraint.RestraintState.uuid(data.getString("executionOperator"));
    }
}
