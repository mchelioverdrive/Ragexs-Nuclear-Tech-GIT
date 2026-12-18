package com.hbm.compat.xenofactions;

import java.util.Map;
import java.util.WeakHashMap;

import api.hbm.world.PetroleumSurvey;
import com.hbm.packet.PacketDispatcher;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

public final class ResourceMapServer {
    public static final String MOD_ID = "hfr";
    private static final String TERRITORY_MAP = "com.hfr.items.ItemMap";
    private static final Map<EntityPlayerMP, ResourceMapPacket> PENDING = new WeakHashMap<>();

    public static void register() {
        if (!Loader.isModLoaded(MOD_ID)) return;
        ResourceMapServer handler = new ResourceMapServer();
        FMLCommonHandler.instance().bus().register(handler);
        MinecraftForge.EVENT_BUS.register(handler);
    }

    static void request(EntityPlayerMP player, ResourceMapPacket packet) {
        if (!Loader.isModLoaded(MOD_ID) || !validCoordinate(packet.x) || !validCoordinate(packet.z)) return;
        synchronized (PENDING) {
            PENDING.put(player, packet);
        }
    }

    private static boolean validCoordinate(int coordinate) {
        return coordinate >= -30000000 && coordinate < 30000000;
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)
            || event.player.ticksExisted % 5 != 0) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        ResourceMapPacket request;
        synchronized (PENDING) {
            request = PENDING.remove(player);
        }
        if (request == null || player.isDead || request.dimension != player.dimension) return;
        PetroleumSurvey.Estimate estimate = PetroleumSurvey.estimate(player.getServerForPlayer(), request.x, request.z);
        PacketDispatcher.wrapper.sendTo(new ResourceMapPacket.Result(request.token, estimate), player);
    }

    @SubscribeEvent
    public void onMapUse(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_AIR || !(event.world instanceof WorldServer)) return;
        ItemStack held = event.entityPlayer.getHeldItem();
        if (held == null || !TERRITORY_MAP.equals(held.getItem().getClass().getName())) return;
        int x = MathHelper.floor_double(event.entityPlayer.posX), z = MathHelper.floor_double(event.entityPlayer.posZ);
        PetroleumSurvey.Estimate result = PetroleumSurvey.estimate((WorldServer) event.world, x, z);
        event.entityPlayer.addChatComponentMessage(result == null
            ? new ChatComponentTranslation("hbm.xf.resources.unknown")
            : new ChatComponentTranslation("hbm.xf.resources.chat", lines(result)));
    }

    static Object[] lines(PetroleumSurvey.Estimate estimate) {
        BiomeGenBase biome = BiomeGenBase.getBiome(estimate.biome);
        return new Object[] {biome == null ? "?" : biome.biomeName, estimate.oil, estimate.oilSand,
            estimate.gas, estimate.oil, estimate.bedrockColumns};
    }
}
