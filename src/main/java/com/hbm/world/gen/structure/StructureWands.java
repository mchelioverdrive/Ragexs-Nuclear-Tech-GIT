package com.hbm.world.gen.structure;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

import com.hbm.config.StructureConfig.Feature;
import com.hbm.dim.duna.WorldGeneratorDuna;
import com.hbm.dim.sirocco.WorldGeneratorSirocco;
import com.hbm.items.tool.ItemSettlementWand;
import com.hbm.items.tool.ItemStructurePlacementWand;
import com.hbm.lib.HbmWorldGen;
import com.hbm.world.gemini.GardenerNests;
import com.hbm.world.gemini.WretchCamps;
import com.hbm.world.gen.FakeCommandBlockGenerator;
import com.hbm.world.gen.MapGenNTMFeatures;
import com.hbm.world.gen.MinotaurLabyrinth;
import com.hbm.world.gen.terrain.GlacierGenerator;
import com.hbm.world.gen.terrain.MapGenImpactCrater;
import com.hbm.world.squirrelstapler.StaplerForest;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

/** Registers one creative test item for each natural feature, using the generator's placement entry point. */
public final class StructureWands {
    @FunctionalInterface
    public interface Placement {
        boolean place(EntityPlayer player, World world, Random random, int x, int y, int z);
    }

    @FunctionalInterface
    public interface QueuedPlacement {
        String place(EntityPlayer player, World world, Random random, int x, int y, int z);
    }

    private static final Map<Feature, QueuedPlacement> PLACEMENTS = new EnumMap<>(Feature.class);

    private StructureWands() { }

    public static void add(Feature feature, Placement placement) {
        addWithResult(feature, (player, world, random, x, y, z) -> placement.place(player, world, random, x, y, z)
            ? "Placed at " + x + ", " + y + ", " + z + "." : "Placement failed at " + x + ", " + y + ", " + z + ".");
    }

    private static void addWithResult(Feature feature, QueuedPlacement placement) {
        if(PLACEMENTS.putIfAbsent(feature, placement) != null) throw new IllegalStateException("Duplicate structure wand " + feature);
    }

    public static void register() {
        LegacyStructureGenerator.registerWands();
        MapGenNTMFeatures.registerWands();
        OverworldSiteGenerator.registerWands();
        BossArenaGenerator.registerWands();
        WorldGeneratorSirocco.registerWands();
        StaplerForest.registerWands();
        HbmWorldGen.registerStructureWands();

        add(Feature.GLACIER, (player, world, random, x, y, z) -> GlacierGenerator.force(world, random, x, y, z));
        add(Feature.OCEAN_TEMPLE, (player, world, random, x, y, z) -> OceanTempleGenerator.force(world, random, x, y, z));
        add(Feature.LAND_OIL_WELL, (player, world, random, x, y, z) -> OilSiteGenerator.force(world, x, y, z, false));
        add(Feature.OFFSHORE_OIL_RIG, (player, world, random, x, y, z) -> OilSiteGenerator.force(world, x, y, z, true));
        add(Feature.MARTIAN_BASE, (player, world, random, x, y, z) -> WorldGeneratorDuna.forceBase(world, x, y, z));
        add(Feature.MINOTAUR_LABYRINTH, (player, world, random, x, y, z) -> MinotaurLabyrinth.force(world, random, x, y, z));
        add(Feature.ICE_SPIKE_CACHE, (player, world, random, x, y, z) -> FakeCommandBlockGenerator.force(world, x, y, z));
        add(Feature.IMPACT_CRATER, (player, world, random, x, y, z) -> MapGenImpactCrater.force(world, random, x, z));
        addWithResult(Feature.GARDENER_NEST, (player, world, random, x, y, z) ->
            GardenerNests.debugSpawn(player, new ChunkCoordinates(x, y, z), true).status);
        addWithResult(Feature.WRETCH_CAMP, (player, world, random, x, y, z) ->
            WretchCamps.forcePlacement(player, new ChunkCoordinates(x, y, z)).status);

        Item neighborhood = new ItemSettlementWand(SettlementKind.NEIGHBORHOOD, "wand_s");
        GameRegistry.registerItem(neighborhood, neighborhood.getUnlocalizedName());
        for(Feature feature : Feature.values()) {
            switch(feature) {
            case RETIRED_WASTE_TANK:
                continue;
            case RESTAURANT: case STORE: case DATA_CENTER: case FARM: case HOUSE: case NEIGHBORHOOD: case MASSIVE_PYRAMID:
                continue; // Save-compatible settlement wands are registered with ModItems.
            default:
                QueuedPlacement placement = PLACEMENTS.get(feature);
                if(placement == null) throw new IllegalStateException("Missing structure wand " + feature);
                Item item = new ItemStructurePlacementWand(feature, placement);
                GameRegistry.registerItem(item, item.getUnlocalizedName());
            }
        }
    }
}
