package com.hbm.tileentity.machine.oil;

import api.hbm.energymk2.EnergyUnits;
import java.util.HashSet;
import java.util.Collections;
import java.util.List;

import com.hbm.blocks.ModBlocks;
import com.hbm.inventory.OreDictManager;
import com.hbm.inventory.RecipesCommon.AStack;
import com.hbm.inventory.RecipesCommon.OreDictStack;
import com.hbm.inventory.UpgradeManagerNT;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.fluid.FluidType;
import com.hbm.dim.SolarSystem;
import com.hbm.inventory.fluid.tank.FluidTank;
import com.hbm.items.machine.ItemMachineUpgrade;
import com.hbm.items.ModItems;
import com.hbm.items.machine.ItemMachineUpgrade.UpgradeType;
import com.hbm.lib.Library;
import com.hbm.machine.MachineDirtyCause;
import com.hbm.machine.MachineExecutionStrategy;
import com.hbm.tileentity.*;
import com.hbm.util.BobMathUtil;
import com.hbm.util.Tuple;
import com.hbm.util.Tuple.Triplet;
import com.hbm.util.fauxpointtwelve.DirPos;

import api.hbm.energymk2.IEnergyReceiverMK2;
import api.hbm.energymk2.IBatteryItem;
import api.hbm.fluid.IFluidStandardTransceiver;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

public abstract class TileEntityOilDrillBase extends TileEntityMachineBase implements IEnergyReceiverMK2, IFluidStandardTransceiver, IConfigurableMachine, IPersistentNBT, IGUIProvider, IUpgradeInfoProvider, IFluidCopiable, IRepairable, com.hbm.realsim.IMachineInfo {
	private static final int TASK_DRILL = 1;
	private static final int TASK_OIL_FIRE = 2;
	private boolean oilBreach;
	private boolean oilFire;
	private Explosion lastOilExplosion;
	private boolean runtimeInitialized;
	private boolean runtimeEnergyMutation;
	private DirPos[] runtimeConnections;
	private int observedOrientation = Integer.MIN_VALUE;
	private int runtimeAfterburn;
	private int casedOilDepth = -1;
	private final UpgradeManagerNT upgradeManager = new UpgradeManagerNT();

	/** World-generated bores stop at their surveyed oil seam. */
	public void setCasedOilDepth(int y) {
		if(y < 1 || y >= yCoord) throw new IllegalArgumentException("Invalid oil bore depth: " + y);
		casedOilDepth = y;
		markDirty();
	}

	private final com.hbm.realsim.FuelCredit afterburnCredit = new com.hbm.realsim.FuelCredit();
    private long lastExtractionTick = Long.MIN_VALUE;
    protected boolean reserveExtractionTick(int interval) {
        long now = worldObj.getTotalWorldTime();
        if(lastExtractionTick != Long.MIN_VALUE && now < lastExtractionTick) { lastExtractionTick = now; return false; }
        if(lastExtractionTick != Long.MIN_VALUE && now - lastExtractionTick < interval) return false;
        lastExtractionTick = now; markDirty(); return true;
    }
    public int indicator = 0;

	public long energyQuanta;

	public FluidTank[] tanks;

	public TileEntityOilDrillBase() {
		super(8);
		tanks = new FluidTank[2];
		tanks[0] = new FluidTank(Fluids.OIL, this instanceof TileEntityMachinePumpjack ? 24 : this instanceof TileEntityMachineFrackingTower ? 48 : 6).withDefaultCapacity();
		tanks[1] = new FluidTank(Fluids.RAW_NATURAL_GAS, this instanceof TileEntityMachinePumpjack ? 4800 : 600).withDefaultCapacity();
		for(FluidTank tank : tanks) this.trackMachineFluidTank(tank);
	}

	@Override public int getMachineExecutionStrategies() {
		return MachineExecutionStrategy.EVENT_DRIVEN | MachineExecutionStrategy.SCHEDULED | MachineExecutionStrategy.COARSE_20;
	}

	@Override public void onMachineRuntimeDirty(int causes) {
		if(worldObj == null || worldObj.isRemote) return;
		runtimeInitialized = true;
		this.refreshConnections();
		for(FluidTank tank : tanks) this.trackMachineFluidTank(tank);
		if((causes & (MachineDirtyCause.INVENTORY | MachineDirtyCause.UPGRADE | MachineDirtyCause.LIFECYCLE)) != 0) this.refreshUpgrades();
		if(oilBreach) {
			indicator = 2;
			if(oilFire && OilInfrastructureFire.hasFuel(tanks[0])) scheduleOilFire();
			this.sendUpdate();
			return;
		}
		this.beginMachineFluidMutation();
		try { this.unloadOutputContainers(); }
		finally { this.endMachineFluidMutation(); }
		this.updateConnections();
		this.evaluateAndSchedule(worldObj.getTotalWorldTime());
		this.sendUpdate();
	}

	@Override public void onMachineCoarsePoll(int cadence) {
		if(cadence != 20 || worldObj == null || worldObj.isRemote || !runtimeInitialized) return;
		if(!oilBreach) {
			this.refreshConnections();
			this.updateConnections();
		}
		this.sendUpdate();
	}

	@Override public void onMachineScheduledTransition(int taskType, int taskSlot, long dueTick) {
		if(taskSlot != 0 || worldObj == null || worldObj.isRemote || !runtimeInitialized) return;
		if(taskType == TASK_OIL_FIRE && oilBreach && oilFire) {
			OilInfrastructureFire.burn(this, tanks[0]);
			if(OilInfrastructureFire.hasFuel(tanks[0])) scheduleOilFire();
			else stopOilFire();
			return;
		}
		if(taskType != TASK_DRILL || oilBreach) return;
		this.beginMachineFluidMutation();
		runtimeEnergyMutation = true;
		try { this.runDrillStep(); }
		finally {
			runtimeEnergyMutation = false;
			this.endMachineFluidMutation();
		}
		this.markDirty();
		this.evaluateAndSchedule(worldObj.getTotalWorldTime());
		this.sendUpdate();
	}

	public boolean damageOilSystem(Explosion explosion) {
		if(worldObj.isRemote || tanks[0].getTankType() != Fluids.OIL) return false;
		if(oilBreach) {
			if(lastOilExplosion != explosion) worldObj.setBlockToAir(xCoord, yCoord, zCoord);
			return true;
		}
		lastOilExplosion = explosion;
		oilBreach = true;
		oilFire = OilInfrastructureFire.hasFuel(tanks[0]);
		cancelMachineTransition(TASK_DRILL, 0);
		oilDamageChanged();
		return true;
	}

	private void scheduleOilFire() {
		scheduleMachineTransition(worldObj.getTotalWorldTime() + OilInfrastructureFire.INTERVAL, TASK_OIL_FIRE, 0);
	}

	private void oilDamageChanged() {
		markChanged();
		markMachineDirty(MachineDirtyCause.CONFIGURATION);
	}

	public void stopOilFire() {
		if(!oilFire || worldObj.isRemote) return;
		oilFire = false;
		cancelMachineTransition(TASK_OIL_FIRE, 0);
		oilDamageChanged();
	}

	@Override public boolean isDamaged() { return oilBreach; }

	@Override public List<AStack> getRepairMaterials() {
		return Collections.singletonList(new OreDictStack(OreDictManager.STEEL.plate(), 4));
	}

	@Override public void repair() {
		if(worldObj.isRemote || !oilBreach) return;
		stopOilFire();
		oilBreach = false;
		oilDamageChanged();
	}

	@Override public void tryExtinguish(World world, int x, int y, int z, EnumExtinguishType type) {
		if(OilInfrastructureFire.isSuppressant(type)) stopOilFire();
	}

	private void refreshConnections() {
		int orientation = this.getBlockMetadata();
		if(runtimeConnections == null || observedOrientation != orientation) {
			runtimeConnections = this.getConPos();
			observedOrientation = orientation;
		}
	}

	private void refreshUpgrades() {
		this.upgradeManager.checkSlots(slots, 5, 7);
		this.speedLevel = Math.min(this.upgradeManager.getLevel(UpgradeType.SPEED), 3);
		this.energyLevel = Math.min(this.upgradeManager.getLevel(UpgradeType.POWER), 3);
		this.overLevel = Math.min(this.upgradeManager.getLevel(UpgradeType.OVERDRIVE), 3) + 1;
		this.runtimeAfterburn = Math.min(this.upgradeManager.getLevel(UpgradeType.AFTERBURN), 3);
	}

	private void unloadOutputContainers() {
		this.tanks[0].unloadTank(1, 2, slots);
		this.tanks[1].unloadTank(3, 4, slots);
	}

	private boolean hasBatteryInput() {
		if(energyQuanta >= this.getEnergyCapacityQuanta() || slots[0] == null) return false;
		if(slots[0].getItem() == ModItems.battery_creative || slots[0].getItem() == ModItems.fusion_core_infinite) return true;
		return slots[0].getItem() instanceof IBatteryItem && ((IBatteryItem) slots[0].getItem()).getStoredEnergyQuanta(slots[0]) > 0;
	}

	private void evaluateAndSchedule(long now) {
		boolean outputFlow = tanks[0].getFill() > 0 || tanks[1].getFill() > 0;
		boolean canDrill = energyQuanta >= this.getPowerReqEff() && tanks[0].getFill() < tanks[0].getMaxFill() && tanks[1].getFill() < tanks[1].getMaxFill();
		if(outputFlow || canDrill || this.hasBatteryInput()) this.scheduleMachineTransition(now + 1L, TASK_DRILL, 0);
		else {
			indicator = 2;
			this.cancelMachineTransition(TASK_DRILL, 0);
		}
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt) {
        afterburnCredit.read(nbt);
        lastExtractionTick = nbt.hasKey("realSimExtractionTick") ? nbt.getLong("realSimExtractionTick") : Long.MIN_VALUE;
		super.readFromNBT(nbt);
		casedOilDepth = nbt.hasKey("casedOilDepth") ? nbt.getInteger("casedOilDepth") : -1;
		oilBreach = nbt.getBoolean("oilBreach");
		oilFire = oilBreach && nbt.getBoolean("oilFire");

		this.energyQuanta = EnergyUnits.readEnergyQuanta(nbt, "power");
		for(int i = 0; i < this.tanks.length; i++)
			this.tanks[i].readFromNBT(nbt, "t" + i);
	}

	@Override
	public void writeToNBT(NBTTagCompound nbt) {
        afterburnCredit.write(nbt);
        nbt.setLong("realSimExtractionTick", lastExtractionTick);
		super.writeToNBT(nbt);
		if(casedOilDepth >= 0) nbt.setInteger("casedOilDepth", casedOilDepth);
		nbt.setBoolean("oilBreach", oilBreach);
		nbt.setBoolean("oilFire", oilFire);

		EnergyUnits.writeEnergyQuanta(nbt, energyQuanta);
		for(int i = 0; i < this.tanks.length; i++)
			this.tanks[i].writeToNBT(nbt, "t" + i);
	}

	@Override
	public void writeNBT(NBTTagCompound nbt) {
        afterburnCredit.write(nbt);
        nbt.setLong("realSimExtractionTick", lastExtractionTick);

		boolean empty = energyQuanta == 0;
		for(FluidTank tank : tanks) if(tank.getFill() > 0) empty = false;

		if(!empty) {
			EnergyUnits.writeEnergyQuanta(nbt, energyQuanta);
			for(int i = 0; i < this.tanks.length; i++) {
				this.tanks[i].writeToNBT(nbt, "t" + i);
			}
		}
	}

	@Override
	public void readNBT(NBTTagCompound nbt) {
        afterburnCredit.read(nbt);
        lastExtractionTick = nbt.hasKey("realSimExtractionTick") ? nbt.getLong("realSimExtractionTick") : Long.MIN_VALUE;
		this.energyQuanta = EnergyUnits.readEnergyQuanta(nbt, "power");
		for(int i = 0; i < this.tanks.length; i++)
			this.tanks[i].readFromNBT(nbt, "t" + i);
	}

	public int speedLevel;
	public int energyLevel;
	public int overLevel;

	@Override
	public void updateEntity() {
		// Drill accounting and world mutation are owned by MachineRuntime.
	}

	private void runDrillStep() {
			this.unloadOutputContainers();
            if(runtimeAfterburn > 0) {
                long recovered = com.hbm.realsim.Combustion.generate(tanks[1], afterburnCredit,
                    Math.min(runtimeAfterburn * 100L, Math.max(0L, getEnergyCapacityQuanta() - energyQuanta)), 200000);
                this.setStoredEnergyQuanta(energyQuanta + recovered);
            }

			this.setStoredEnergyQuanta(Library.chargeTEFromItems(slots, 0, energyQuanta, this.getEnergyCapacityQuanta()));

			for(DirPos pos : runtimeConnections) {
				if(tanks[0].getFill() > 0) this.sendFluid(tanks[0], worldObj, pos.getX(), pos.getY(), pos.getZ(), pos.getDir());
				if(tanks[1].getFill() > 0) this.sendFluid(tanks[1], worldObj, pos.getX(), pos.getY(), pos.getZ(), pos.getDir());
			}

			if(this.energyQuanta >= this.getPowerReqEff() && this.tanks[0].getFill() < this.tanks[0].getMaxFill() && this.tanks[1].getFill() < this.tanks[1].getMaxFill()) {

				this.setStoredEnergyQuanta(this.energyQuanta - this.getPowerReqEff());

				if(worldObj.getTotalWorldTime() % getDelayEff() == 0) {
					this.indicator = 0;

					int depth = casedOilDepth >= 0 ? casedOilDepth : getDrillDepth();
					for(int y = yCoord - 1; y >= depth; y--) {

						if(casedOilDepth >= 0 && y == depth) {
							if(!trySuck(y)) this.indicator = 1;
							break;
						}

						if(worldObj.getBlock(xCoord, y, zCoord) != ModBlocks.oil_pipe) {

							if(casedOilDepth >= 0) {
								// A missing section can be redrilled without tapping an unsurveyed source.
								if(worldObj.getTileEntity(xCoord, y, zCoord) == null && !canSuckBlock(worldObj.getBlock(xCoord, y, zCoord)))
									tryDrill(y);
								else this.indicator = 1;
								break;
							}

							if(trySuck(y)) {
								break;
							} else {
								tryDrill(y);
								break;
							}
						}

						if(y == depth)
							this.indicator = 1;
					}
				}

			} else {
				this.indicator = 2;
			}

	}

	public void sendUpdate() {
		NBTTagCompound data = new NBTTagCompound();
		EnergyUnits.writeEnergyQuanta(data, energyQuanta);
		data.setInteger("indicator", this.indicator);
		data.setBoolean("oilBreach", oilBreach);
		for(int i = 0; i < tanks.length; i++) tanks[i].writeToNBT(data, "t" + i);
		this.networkPack(data, 25);
	}

	public void networkUnpack(NBTTagCompound nbt) {
		super.networkUnpack(nbt);

		this.energyQuanta = EnergyUnits.readEnergyQuanta(nbt, "power");
		this.indicator = nbt.getInteger("indicator");
		this.oilBreach = nbt.getBoolean("oilBreach");
		for(int i = 0; i < tanks.length; i++) tanks[i].readFromNBT(nbt, "t" + i);
	}

	public boolean canPump() {
		return true;
	}

	@Override
	public void setInventorySlotContents(int i, ItemStack stack) {
		super.setInventorySlotContents(i, stack);

		if(stack != null && i >= 5 && i <= 7 && stack.getItem() instanceof ItemMachineUpgrade)
			worldObj.playSoundEffect(xCoord + 0.5, yCoord + 1.5, zCoord + 0.5, "hbm:item.upgradePlug", 1.0F, 1.0F);
	}

	public int getPowerReqEff() {
		int req = this.getPowerReq();
		return (req + (req / 4 * this.speedLevel) - (req / 4 * this.energyLevel)) * this.overLevel;
	}

	public int getDelayEff() {
		int delay = getDelay();
		return Math.max((delay - (delay / 4 * this.speedLevel) + (delay / 10 * this.energyLevel)) / this.overLevel, 1);
	}

	public abstract int getPowerReq();
	public abstract int getDelay();

    /** Configuration snapshot for read-only production displays; never probes the world. */
    public ExtractionProfile getExtractionProfile() { return null; }
    public static final class ExtractionProfile {
        public final int interval, oil, dunaOil, bedrockOil, gasMin, gasMax, bedGasMin, bedGasMax, gasDeposit, petroleumMin, petroleumMax, solution;
        public final double depletion, dunaDepletion;
        public ExtractionProfile(int interval, int oil, int dunaOil, int bedrockOil, int gasMin, int gasMax, int bedGasMin, int bedGasMax,
                int gasDeposit, int petroleumMin, int petroleumMax, double depletion, double dunaDepletion, int solution) {
            this.interval = interval; this.oil = Math.max(0, Math.min(1, oil)); this.dunaOil = Math.max(0, Math.min(1, dunaOil));
            this.bedrockOil = Math.max(0, Math.min(1, bedrockOil)); this.gasMin = Math.max(0, gasMin); this.gasMax = Math.max(this.gasMin, gasMax);
            this.bedGasMin = Math.max(0, bedGasMin); this.bedGasMax = Math.max(this.bedGasMin, bedGasMax);
            this.gasDeposit = gasDeposit; this.petroleumMin = Math.max(0, petroleumMin); this.petroleumMax = Math.max(this.petroleumMin, petroleumMax);
            this.depletion = depletion; this.dunaDepletion = dunaDepletion; this.solution = solution;
        }
    }

	public void tryDrill(int y) {
		Block b = worldObj.getBlock(xCoord, y, zCoord);

		if(b == Blocks.bedrock) {
			this.indicator = 0;
			return;
		}

		if(b.getExplosionResistance(null) < 1000) {
			onDrill(y);
			worldObj.setBlock(xCoord, y, zCoord, ModBlocks.oil_pipe);
		} else {
			this.indicator = 2;
		}
	}

	public void onDrill(int y) { }

	public int getDrillDepth() {
		//tiering shit so ores have to be enabled award
		//fuck you we milk regular bedrock here sir
		return 0;
	}

	public boolean trySuck(int y) {

		Block b = worldObj.getBlock(xCoord, y, zCoord);

		if(!canSuckBlock(b))
			return false;

		if(!this.canPump())
			return true;

		trace.clear();

		return suckRec(xCoord, y, zCoord, 0);
	}

	public boolean canSuckBlock(Block b) {
		return b == ModBlocks.ore_oil || b == ModBlocks.ore_oil_empty || b == ModBlocks.ore_gas || b == ModBlocks.ore_gas_empty || b == Blocks.bedrock;
	}

	protected HashSet<Tuple.Triplet<Integer, Integer, Integer>> trace = new HashSet();

	public boolean suckRec(int x, int y, int z, int layer) {

		if(casedOilDepth >= 0 && !worldObj.blockExists(x, y, z)) return false;

		Triplet<Integer, Integer, Integer> pos = new Triplet(x, y, z);

		if(trace.contains(pos))
			return false;

		trace.add(pos);

		if(layer > 64)
			return false;

		Block b = worldObj.getBlock(x, y, z);
		if(casedOilDepth >= 0 && ((b != ModBlocks.ore_oil && b != ModBlocks.ore_oil_empty)
				|| worldObj.getBlockMetadata(x, y, z) != 0)) return false;

		if(b == ModBlocks.ore_oil || b == Blocks.bedrock || b == ModBlocks.ore_gas) {
			doSuck(x, y, z);
			return true;
		}

		if(b == ModBlocks.ore_oil_empty || b == ModBlocks.ore_gas_empty) {
			ForgeDirection[] dirs = BobMathUtil.getShuffledDirs();

			for(ForgeDirection dir : dirs) {
				if(suckRec(x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ, layer + 1))
					return true;
			}
		}

		return false;
	}

	public void doSuck(int x, int y, int z) {
		Block b = worldObj.getBlock(x, y, z);

		if(b == ModBlocks.ore_oil || b == ModBlocks.ore_gas || b == Blocks.bedrock) {
			onSuck(x, y, z);
		}
	}

    /** Atomic world-source admission. Existing incompatible/over-cap stock is drainable, never relabelled/clamped. */
    public static boolean storeExtractionProducts(FluidTank primary, FluidType primaryType, int amount, FluidTank secondary, FluidType secondaryType, int coproduct) {
        if(amount < 0 || coproduct < 0 || amount == 0 && coproduct == 0) return false;
        if((long) primary.getFill() + amount > primary.getMaxFill() || (long) secondary.getFill() + coproduct > secondary.getMaxFill()) return false;
        if(primary.getFill() > 0 && primary.getTankType() != primaryType || secondary.getFill() > 0 && secondary.getTankType() != secondaryType) return false;
        if(!primary.configureForRecipe(primaryType, 0) || !secondary.configureForRecipe(secondaryType, 0)) return false;
        primary.setFill(primary.getFill() + amount); secondary.setFill(secondary.getFill() + coproduct); return true;
    }
    private int gasYield(int minimum, int maximum) {
        int lo = Math.max(0, minimum), hi = Math.max(lo, maximum);
        return lo == hi ? lo : lo + worldObj.rand.nextInt(hi - lo + 1);
    }
    private int extractionBuffer(int quantity, int interval) {
        return Math.toIntExact(Math.max(1L, Math.max(quantity, com.hbm.realsim.PetroleumProcesses.ceilDiv((long) quantity * 1200, interval))));
    }
    /** One authoritative geological extraction path shared by well, pumpjack and stimulation tower. */
    protected boolean extractDeposit(int x, int y, int z, int interval, int normalOil, int dunaOil, int bedrockOil,
            int gasMin, int gasMax, int bedGasMin, int bedGasMax, int gasDeposit, int petroleumMin, int petroleumMax, double depletion, double dunaDepletion) {
        Block block = worldObj.getBlock(x, y, z); int meta = worldObj.getBlockMetadata(x, y, z);
        FluidType primary = Fluids.OIL, secondary = Fluids.RAW_NATURAL_GAS; Block exhausted = ModBlocks.ore_oil_empty;
        int amount, gas, maxPrimary, maxSecondary; double chance = depletion;
        if(block == ModBlocks.ore_oil) {
            boolean duna = meta == SolarSystem.Body.DUNA.ordinal();
            primary = meta == SolarSystem.Body.LAYTHE.ordinal() ? Fluids.OIL_DS : Fluids.OIL;
            amount = Math.max(0, Math.min(1, duna ? dunaOil : normalOil)); gas = gasYield(gasMin, gasMax);
            maxPrimary = 1; maxSecondary = Math.max(Math.max(0, gasMin), gasMax); if(duna) chance = dunaDepletion;
        } else if(block == Blocks.bedrock) {
            amount = Math.max(0, Math.min(1, bedrockOil)); gas = gasYield(bedGasMin, bedGasMax);
            maxPrimary = 1; maxSecondary = Math.max(Math.max(0, bedGasMin), bedGasMax);
        } else if(block == ModBlocks.ore_gas && gasDeposit > 0) {
            primary = Fluids.RAW_NATURAL_GAS; secondary = Fluids.PETROLEUM; exhausted = ModBlocks.ore_gas_empty;
            amount = gasDeposit; gas = gasYield(petroleumMin, petroleumMax);
            maxPrimary = gasDeposit; maxSecondary = Math.max(Math.max(0, petroleumMin), petroleumMax);
        } else return false;
        tanks[0].resizePreservingContents(extractionBuffer(maxPrimary, interval)); tanks[1].resizePreservingContents(extractionBuffer(maxSecondary, interval));
        if(!reserveExtractionTick(interval)) return false;
        boolean stored;
        beginMachineFluidMutation();
        try { stored = storeExtractionProducts(tanks[0], primary, amount, tanks[1], secondary, gas); }
        finally { endMachineFluidMutation(); }
        if(!stored) return false;
        if(block != Blocks.bedrock && worldObj.rand.nextDouble() < chance) worldObj.setBlock(x, y, z, exhausted, meta, 3);
        markDirty(); return true;
    }

	public abstract void onSuck(int x, int y, int z);

	@Override
	public void setStoredEnergyQuanta(long i) {
		if(this.energyQuanta == i) return;
		this.energyQuanta = i;
		this.markPowerNetDirty();
		if(!runtimeEnergyMutation) this.markMachineEnergyDirty();
	}

	@Override
	public long getStoredEnergyQuanta() {
		return this.energyQuanta;
	}

	@Override
	public AxisAlignedBB getRenderBoundingBox() {
		return TileEntity.INFINITE_EXTENT_AABB;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public double getMaxRenderDistanceSquared() {
		return 65536.0D;
	}

	@Override
	public FluidTank[] getSendingTanks() {
		return tanks;
	}

	@Override
	public FluidTank[] getReceivingTanks() {
		return new FluidTank[0];
	}

	@Override
	public FluidTank[] getAllTanks() {
		return tanks;
	}

	public abstract DirPos[] getConPos();

	protected final DirPos[] getRuntimeConnections() {
		this.refreshConnections();
		return runtimeConnections;
	}

	protected void updateConnections() {
		for(DirPos pos : getRuntimeConnections()) {
			this.trySubscribe(worldObj, pos.getX(), pos.getY(), pos.getZ(), pos.getDir());
		}
	}

	@Override
	public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
		return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE || type == UpgradeType.AFTERBURN;
	}

	@Override
	public int getMaxLevel(UpgradeType type) {
		if(type == UpgradeType.SPEED) return 3;
		if(type == UpgradeType.POWER) return 3;
		if(type == UpgradeType.AFTERBURN) return 3;
		if(type == UpgradeType.OVERDRIVE) return 3;
		return 0;
	}

	@Override
	public FluidTank getTankToPaste() {
		return null;
	}

    @Override public long getMachineDemandWatts() { return (worldObj == null ? getPowerReq() : getPowerReqEff()) * 10L; }
    @Override public void appendMachineInfo(java.util.List<String> lines, boolean live) {
        if(live) lines.add("Pumping demand follows installed controls and upgrades");
        lines.add("Reservoir/terrain eligibility and free product buffers are required");
    }
}
