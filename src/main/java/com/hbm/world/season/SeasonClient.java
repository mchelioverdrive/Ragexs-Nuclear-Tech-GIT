package com.hbm.world.season;

import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import java.lang.reflect.Field;

@SideOnly(Side.CLIENT)
public final class SeasonClient {
    private SeasonClient() { }

    public static void receive(MessageContext context, int dimension, SeasonClimate climate) {
        Minecraft client = Minecraft.getMinecraft();
        NetHandlerPlayClient connection = context.getClientHandler();
        client.func_152344_a(() -> {
            if(client.getNetHandler() == connection) accept(client.theWorld, dimension, climate);
        });
    }

    private static void accept(World world, int dimension, SeasonClimate climate) {
        if(world == null || world.provider.dimensionId != dimension) return;
        SeasonClimate previous = Seasons.climate(world);
        Seasons.setClientClimate(world, climate);
        if(previous == null && climate == null) return;
        if(previous != null && climate != null && previous.season == climate.season
                && previous.dimensionStrength == climate.dimensionStrength
                && previous.biomeStrengths.equals(climate.biomeStrengths)) return;
        Minecraft client = Minecraft.getMinecraft();
        if(client.renderViewEntity == null) return;
        int radius = client.gameSettings.renderDistanceChunks * 16;
        int x = MathHelper.floor_double(client.renderViewEntity.posX);
        int z = MathHelper.floor_double(client.renderViewEntity.posZ);
        world.markBlockRangeForRenderUpdate(x - radius, 0, z - radius, x + radius, 255, z + radius);
    }

    public static float precipitationTemperature(Object source, int x, int y, int z) {
        BiomeGenBase biome = (BiomeGenBase) source;
        World world = Minecraft.getMinecraft().theWorld;
        SeasonClimate climate = Seasons.climate(world);
        float strength = climate == null ? 0F : climate.strength(biome);
        if(strength == 0F) return biome.getFloatTemperature(x, y, z);
        return SeasonWeather.adjustTemperature(biome.getFloatTemperature(x, world.getPrecipitationHeight(x, z), z), climate, strength);
    }

    public static boolean canRain(Object biome) {
        return SeasonWeather.canRain(biome, Minecraft.getMinecraft().theWorld);
    }

    public static int grass(Object source, int x, int y, int z, Object access) {
        BiomeGenBase biome = (BiomeGenBase) source;
        return tint(biome.getBiomeGrassColor(x, y, z), biome, access, false);
    }

    public static int foliage(Object source, int x, int y, int z, Object access) {
        BiomeGenBase biome = (BiomeGenBase) source;
        return tint(biome.getBiomeFoliageColor(x, y, z), biome, access, true);
    }

    public static int birch(int color, Object access, int x, int z) {
        if(!Seasons.hasClientClimate()) return color;
        return tint(color, ((IBlockAccess) access).getBiomeGenForCoords(x, z), access, true);
    }

    private static int tint(int color, BiomeGenBase biome, Object access, boolean foliage) {
        if(!Seasons.hasClientClimate()) return color;
        SeasonClimate climate = Seasons.climate(renderWorld(access));
        if(climate == null) return color;
        Season season = climate.season;
        float blend = Math.min(1F, season.tint * climate.strength(biome));
        if(blend == 0F) return color;
        int target = foliage ? season.foliage : season.grass;
        return mix(color >> 16, target >> 16, blend) << 16
                | mix(color >> 8, target >> 8, blend) << 8
                | mix(color, target, blend);
    }

    private static int mix(int color, int target, float blend) {
        int base = color & 255;
        return Math.round(base + ((target & 255) - base) * blend);
    }

    private static World renderWorld(Object access) {
        if(access instanceof World) return (World) access;
        if(!(access instanceof ChunkCache)) return null;
        try {
            return (World) CacheField.WORLD.get(access);
        } catch(IllegalAccessException failure) {
            throw new IllegalStateException("Cannot read the chunk render cache's world", failure);
        }
    }

    private static final class CacheField {
        static final Field WORLD = ReflectionHelper.findField(ChunkCache.class, "worldObj", "field_72815_e");
    }
}
