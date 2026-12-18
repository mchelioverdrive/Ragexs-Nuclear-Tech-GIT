package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.play.server.S2FPacketSetSlot;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.ExplosionEvent;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Each unit away from its deposit increases one player's debt and reduces the shared stock. */
public final class UnderworldGreed extends WorldSavedData {
    private static final String DATA = "rnt_underworld_greed";
    static final int TREASURY_X = 2304;
    private static final int STOCK = 8, HANDFUL = 4;
    private static final Map<EntityPlayerMP, Long> WARNINGS = new WeakHashMap<>();
    static Block deposit;
    private static Item stolenGold;

    private final Map<UUID, Map<ChunkCoordinates, Claim>> debts = new HashMap<>();
    private final Map<ChunkCoordinates, Integer> absent = new HashMap<>();

    private static final class Claim {
        UUID token;
        int quantity;

        Claim(UUID token) { this.token = token; }
    }

    public UnderworldGreed(String name) { super(name); }

    static void register() {
        deposit = new Deposit().setBlockName("underworld_gold_deposit");
        GameRegistry.registerBlock(deposit, null, "underworld_gold_deposit");
        stolenGold = new StolenGold().setUnlocalizedName("underworld_stolen_gold").setTextureName("minecraft:gold_ingot");
        GameRegistry.registerItem(stolenGold, "underworld_stolen_gold");
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    private static UnderworldGreed get(World world) {
        UnderworldGreed ledger = (UnderworldGreed) world.mapStorage.loadData(UnderworldGreed.class, DATA);
        if(ledger == null) {
            ledger = new UnderworldGreed(DATA);
            world.mapStorage.setData(DATA, ledger);
        }
        return ledger;
    }

    private static boolean mayCollect(EntityPlayerMP player) {
        return player.isEntityAlive() && !(player instanceof FakePlayer) && !player.capabilities.isCreativeMode
                && UnderworldEvents.inside(player.worldObj) && UnderworldProgress.current(player) == UnderworldRegion.GREED
                && UnderworldProgress.authorized(player, UnderworldRegion.GREED);
    }

    static boolean isBound(EntityPlayerMP player) {
        return isBound(player, player.worldObj);
    }

    static boolean isBound(EntityPlayerMP player, World world) {
        return UnderworldConfig.greedPunishment && !player.capabilities.isCreativeMode
                && get(world).debts.containsKey(player.getUniqueID());
    }

    static boolean generatesDeposits() {
        return UnderworldConfig.generateGreedDeposits && UnderworldConfig.greedDepositDensity > 0;
    }

    static void warn(EntityPlayerMP player) {
        long now = player.worldObj.getTotalWorldTime();
        Long last = WARNINGS.get(player);
        if(last != null && now >= last && now - last < UnderworldConfig.greedWarningCooldown) return;
        WARNINGS.put(player, now);
        message(player, "underworld.greed.barred");
        showObjective(player);
    }

    static boolean showObjective(EntityPlayerMP player) {
        if(!isBound(player)) return false;
        Map<ChunkCoordinates, Claim> entries = get(player.worldObj).debts.get(player.getUniqueID());
        ChunkCoordinates nearest = null;
        double distance = Double.MAX_VALUE;
        for(ChunkCoordinates point : entries.keySet()) {
            double candidate = player.getDistanceSq(point.posX + 0.5, point.posY + 0.5, point.posZ + 0.5);
            if(candidate < distance) {
                nearest = point;
                distance = candidate;
            }
        }
        message(player, "underworld.greed.objective");
        message(player, "underworld.greed.objective.return");
        message(player, "underworld.greed.status", total(entries));
        if(nearest != null) {
            describeDeposit(player, nearest, entries.get(nearest).quantity);
            if(distance > 36) {
                direction(player, nearest.posX - MathHelper.floor_double(player.posX), "east", "west");
                direction(player, nearest.posZ - MathHelper.floor_double(player.posZ), "south", "north");
            }
        }
        message(player, "underworld.greed.interaction");
        return true;
    }

    static void repairNearby(EntityPlayerMP player) {
        if(UnderworldProgress.current(player) != UnderworldRegion.GREED) return;
        World world = player.worldObj;
        UnderworldGreed ledger = get(world);
        Map<ChunkCoordinates, Claim> entries = ledger.debts.get(player.getUniqueID());
        if(entries == null) return;
        for(ChunkCoordinates point : entries.keySet()) {
            if(player.getDistanceSq(point.posX + 0.5, point.posY + 0.5, point.posZ + 0.5) <= 24 * 24)
                ledger.restoreDeposit(world, point, true);
        }
    }

    static int clear(WorldServer world, UUID owner) {
        UnderworldGreed ledger = get(world);
        Map<ChunkCoordinates, Claim> entries = ledger.debts.remove(owner);
        if(entries == null) return 0;
        int cleared = 0;
        for(Map.Entry<ChunkCoordinates, Claim> entry : entries.entrySet()) {
            int quantity = entry.getValue().quantity;
            cleared += quantity;
            ledger.adjustStock(entry.getKey(), -quantity);
            ledger.restoreDeposit(world, entry.getKey(), true);
        }
        ledger.markDirty();
        return cleared;
    }

    private static int total(Map<ChunkCoordinates, Claim> entries) {
        return entries.values().stream().mapToInt(claim -> claim.quantity).sum();
    }

    private int available(ChunkCoordinates point) { return STOCK - absent.getOrDefault(point, 0); }

    private void adjustStock(ChunkCoordinates point, int delta) {
        int quantity = absent.getOrDefault(point, 0) + delta;
        if(quantity == 0) absent.remove(point);
        else absent.put(point, quantity);
    }

    private void restoreDeposit(World world, ChunkCoordinates point, boolean rebuild) {
        int x = point.posX, y = point.posY, z = point.posZ;
        if(!UnderworldEvents.inside(world) || !world.blockExists(x, y, z)) return;
        int metadata = available(point) > 0 ? 1 : 0;
        if(world.getBlock(x, y, z) == deposit) {
            if(world.getBlockMetadata(x, y, z) != metadata) world.setBlockMetadataWithNotify(x, y, z, metadata, 2);
        } else if(rebuild) {
            world.setBlock(x, y, z, deposit, metadata, 3);
            if(y == UnderworldRegion.floorOfRoad(x) + 1 && world.isAirBlock(x, y - 1, z))
                world.setBlock(x, y - 1, z, Blocks.stonebrick);
        }
    }

    private void take(EntityPlayerMP player, ChunkCoordinates point) {
        if(!UnderworldConfig.greedPunishment) return;
        int amount = Math.min(HANDFUL, available(point));
        restoreDeposit(player.worldObj, point, false);
        if(amount == 0) {
            message(player, "underworld.greed.empty");
            return;
        }
        UUID owner = player.getUniqueID();
        Map<ChunkCoordinates, Claim> entries = debts.get(owner);
        Claim claim = entries == null ? null : entries.get(point);
        if(claim == null) claim = new Claim(UUID.randomUUID());
        ItemStack stack = token(point, owner, claim.token, amount);
        player.inventory.addItemStackToInventory(stack);
        int taken = amount - stack.stackSize;
        if(taken <= 0) {
            message(player, "underworld.greed.no_room");
            return;
        }
        debts.computeIfAbsent(owner, ignored -> new LinkedHashMap<>()).put(point, claim);
        claim.quantity += taken;
        adjustStock(point, taken);
        markDirty();
        restoreDeposit(player.worldObj, point, false);
        player.inventory.markDirty();
        player.openContainer.detectAndSendChanges();
        message(player, "underworld.greed.taken");
        showObjective(player);
    }

    private void use(EntityPlayerMP player, ChunkCoordinates point) {
        UUID owner = player.getUniqueID();
        Map<ChunkCoordinates, Claim> entries = debts.get(owner);
        Claim claim = entries == null ? null : entries.get(point);
        ItemStack held = player.getHeldItem();
        if(held != null && held.getItem() == stolenGold) {
            if(claim == null || !matches(held, point, owner, claim.token)) {
                message(player, "underworld.greed.wrong_deposit");
                showObjective(player);
                return;
            }
            int amount = Math.min(claim.quantity, player.isSneaking() ? 1 : held.stackSize);
            held.stackSize -= amount;
            if(held.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            claim.quantity -= amount;
            adjustStock(point, -amount);
            if(claim.quantity == 0) entries.remove(point);
            if(entries.isEmpty()) debts.remove(owner);
            markDirty();
            restoreDeposit(player.worldObj, point, false);
            player.inventory.markDirty();
            player.openContainer.detectAndSendChanges();
            if(entries.isEmpty()) {
                message(player, "underworld.greed.returned");
                UnderworldProgress.showGreedRoute(player);
            } else {
                message(player, "underworld.greed.remaining", total(entries));
                showObjective(player);
            }
        } else if(held == null && player.isSneaking() && claim != null) {
            recover(player, point, claim);
        } else {
            message(player, "underworld.greed.hint");
            if(claim != null) showObjective(player);
        }
    }

    private void recover(EntityPlayerMP player, ChunkCoordinates point, Claim claim) {
        UUID owner = player.getUniqueID();
        ItemStack[] slots = player.inventory.mainInventory;
        ItemStack cursor = player.inventory.getItemStack();
        boolean claimedCursor = matches(cursor, point, owner, claim.token);
        int carried = claimedCursor ? cursor.stackSize : 0;
        int target = player.inventory.getFirstEmptyStack();
        for(int i = 0; i < slots.length; i++) {
            if(!matches(slots[i], point, owner, claim.token)) continue;
            carried += slots[i].stackSize;
            if(target < 0) target = i;
        }
        if(carried >= claim.quantity) {
            message(player, "underworld.greed.complete_stack");
            return;
        }
        if(target < 0) {
            message(player, "underworld.greed.no_room");
            return;
        }
        // A chest or unloaded item entity cannot be searched reliably. Its token loses validity here.
        for(int i = 0; i < slots.length; i++) {
            if(matches(slots[i], point, owner, claim.token)) player.inventory.setInventorySlotContents(i, null);
        }
        if(claimedCursor) {
            player.inventory.setItemStack(null);
            player.playerNetServerHandler.sendPacket(new S2FPacketSetSlot(-1, -1, null));
        }
        claim.token = UUID.randomUUID();
        player.inventory.setInventorySlotContents(target, token(point, owner, claim.token, claim.quantity));
        markDirty();
        player.inventory.markDirty();
        player.openContainer.detectAndSendChanges();
        message(player, "underworld.greed.recovered", claim.quantity - carried);
        showObjective(player);
    }

    private static ItemStack token(ChunkCoordinates point, UUID owner, UUID nonce, int amount) {
        ItemStack stack = new ItemStack(stolenGold, amount);
        NBTTagCompound tag = new NBTTagCompound();
        writePoint(tag, point);
        tag.setString("owner", owner.toString());
        tag.setString("token", nonce.toString());
        stack.setTagCompound(tag);
        return stack;
    }

    private static boolean matches(ItemStack stack, ChunkCoordinates point, UUID owner, UUID nonce) {
        if(stack == null || stack.getItem() != stolenGold || !stack.hasTagCompound()) return false;
        NBTTagCompound tag = stack.getTagCompound();
        return nonce.toString().equals(tag.getString("token")) && owner.toString().equals(tag.getString("owner"))
                && point.posX == tag.getInteger("x") && point.posY == tag.getInteger("y") && point.posZ == tag.getInteger("z");
    }

    private static void describeDeposit(EntityPlayerMP player, ChunkCoordinates point, int amount) {
        message(player, "underworld.greed.deposit", amount, point.posX, point.posY, point.posZ);
    }

    private static void direction(EntityPlayerMP player, int offset, String positive, String negative) {
        if(offset != 0) message(player, "underworld.greed.direction." + (offset > 0 ? positive : negative), Math.abs(offset));
    }

    private static void message(EntityPlayerMP player, String key, Object... args) {
        player.addChatMessage(new ChatComponentTranslation(key, args));
    }

    private static ChunkCoordinates point(NBTTagCompound tag) {
        return new ChunkCoordinates(tag.getInteger("x"), tag.getInteger("y"), tag.getInteger("z"));
    }

    private static void writePoint(NBTTagCompound tag, ChunkCoordinates point) {
        tag.setInteger("x", point.posX);
        tag.setInteger("y", point.posY);
        tag.setInteger("z", point.posZ);
    }

    @Override public void readFromNBT(NBTTagCompound data) {
        debts.clear();
        absent.clear();
        NBTTagList records = data.getTagList("claims", 10);
        for(int i = 0; i < records.tagCount(); i++) {
            NBTTagCompound tag = records.getCompoundTagAt(i);
            ChunkCoordinates point = point(tag);
            if(UnderworldRegion.at(point.posX, point.posZ) != UnderworldRegion.GREED || point.posY <= 0 || point.posY >= 255) continue;
            UUID owner, token;
            try {
                owner = UUID.fromString(tag.getString("owner"));
                token = UUID.fromString(tag.getString("token"));
            } catch(IllegalArgumentException malformed) {
                continue;
            }
            int quantity = Math.min(tag.getInteger("quantity"), available(point));
            if(quantity <= 0) continue;
            Map<ChunkCoordinates, Claim> entries = debts.computeIfAbsent(owner, ignored -> new LinkedHashMap<>());
            if(entries.containsKey(point)) continue;
            Claim claim = new Claim(token);
            claim.quantity = quantity;
            entries.put(point, claim);
            adjustStock(point, quantity);
        }
    }

    @Override public void writeToNBT(NBTTagCompound data) {
        NBTTagList records = new NBTTagList();
        debts.forEach((owner, entries) -> entries.forEach((point, claim) -> {
            NBTTagCompound tag = new NBTTagCompound();
            writePoint(tag, point);
            tag.setString("owner", owner.toString());
            tag.setString("token", claim.token.toString());
            tag.setInteger("quantity", claim.quantity);
            records.appendTag(tag);
        }));
        data.setTag("claims", records);
    }

    private static final class Deposit extends Block {
        Deposit() {
            super(Material.rock);
            setBlockUnbreakable();
            setResistance(6000000);
            setStepSound(soundTypeMetal);
            setBlockTextureName("minecraft:gold_block");
        }

        @Override @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int metadata) {
            return metadata == 0 ? Blocks.stonebrick.getIcon(side, 3) : Blocks.gold_block.getIcon(side, 0);
        }

        @Override public int getMobilityFlag() { return 2; }
        @Override public boolean canDropFromExplosion(Explosion explosion) { return false; }
        @Override public int quantityDropped(java.util.Random random) { return 0; }
        @Override public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean harvest) { return false; }

        @Override public void onBlockClicked(World world, int x, int y, int z, EntityPlayer player) {
            if(!world.isRemote && player instanceof EntityPlayerMP && mayCollect((EntityPlayerMP) player))
                get(world).take((EntityPlayerMP) player, new ChunkCoordinates(x, y, z));
        }

        @Override public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
            if(!world.isRemote && player instanceof EntityPlayerMP && mayCollect((EntityPlayerMP) player))
                get(world).use((EntityPlayerMP) player, new ChunkCoordinates(x, y, z));
            return true;
        }
    }

    private static final class StolenGold extends Item {
        @Override public boolean doesSneakBypassUse(World world, int x, int y, int z, EntityPlayer player) {
            return world.getBlock(x, y, z) == deposit;
        }

        @Override @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
            if(!stack.hasTagCompound()) return;
            ChunkCoordinates point = point(stack.getTagCompound());
            lines.add(StatCollector.translateToLocalFormatted("underworld.greed.deposit", stack.stackSize, point.posX, point.posY, point.posZ));
        }
    }

    public static final class Events {
        @SubscribeEvent(priority = EventPriority.HIGHEST) public void protect(BlockEvent.BreakEvent event) {
            if(event.block == deposit && UnderworldEvents.inside(event.world)) event.setCanceled(true);
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST) public void protect(BlockEvent.PlaceEvent event) {
            if(!event.world.isRemote && UnderworldEvents.inside(event.world)
                    && UnderworldRegion.at(event.x, event.z) == UnderworldRegion.GREED
                    && get(event.world).absent.containsKey(new ChunkCoordinates(event.x, event.y, event.z))) event.setCanceled(true);
        }

        @SubscribeEvent public void protect(ExplosionEvent.Detonate event) {
            if(UnderworldEvents.inside(event.world)) event.getAffectedBlocks().removeIf(
                    point -> event.world.getBlock(point.chunkPosX, point.chunkPosY, point.chunkPosZ) == deposit);
        }

        @SubscribeEvent public void loadDeposits(ChunkEvent.Load event) {
            if(event.world.isRemote || !UnderworldEvents.inside(event.world)) return;
            Chunk chunk = event.getChunk();
            int baseX = chunk.xPosition << 4, baseZ = chunk.zPosition << 4;
            if(UnderworldRegion.at(baseX, baseZ) != UnderworldRegion.GREED
                    || baseZ > UnderworldRegion.ROAD_Z + 13 || baseZ + 15 < UnderworldRegion.ROAD_Z - 13) return;
            UnderworldGreed ledger = get(event.world);
            for(int x = 0; x < 16; x++) for(int z = 0; z < 16; z++) {
                int worldX = baseX + x, worldZ = baseZ + z, floor = UnderworldRegion.floorOfRoad(worldX);
                int offset = Math.abs(worldZ - UnderworldRegion.ROAD_Z);
                if(offset > 13) continue;
                if(worldX == TREASURY_X && offset >= 7 && generatesDeposits()) migratePillar(chunk, x, z, floor);
                for(int y = floor + 1; y <= floor + 4; y++) {
                    if(chunk.getBlock(x, y, z) != deposit) continue;
                    int metadata = ledger.available(new ChunkCoordinates(worldX, y, worldZ)) > 0 ? 1 : 0;
                    if(chunk.getBlockMetadata(x, y, z) != metadata) chunk.setBlockMetadata(x, y, z, metadata);
                }
            }
        }

        private static void migratePillar(Chunk chunk, int x, int z, int floor) {
            if(chunk.getBlock(x, floor, z) != Blocks.stonebrick) return;
            for(int y = floor + 1; y <= floor + 4; y++) if(chunk.getBlock(x, y, z) != Blocks.gold_block) return;
            for(int y = floor + 1; y <= floor + 4; y++) chunk.func_150807_a(x, y, z, deposit, 1);
        }
    }
}
