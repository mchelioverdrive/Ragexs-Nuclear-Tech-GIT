package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** The spine uses fixed coordinates so changing region width cannot move saved checkpoints. */
public enum UnderworldRegion {
    LEGACY(0, "Acheron", -11, 51),
    LIMBO(1, "Limbo", 528, 1000),
    LUST(2, "Lust", 1040, 1512),
    GLUTTONY(3, "Gluttony", 1552, 2024),
    GREED(4, "Greed", 2064, 2536),
    WRATH(5, "Wrath", 2576, 3048),
    DIS(5, "City of Dis", 3080, 3304),
    HERESY(6, "Heresy", 3344, 3816),
    VIOLENCE_OUTER(7, "Phlegethon", 3856, 4328),
    VIOLENCE_MIDDLE(7, "Wood of the Suicides", 4368, 4840),
    VIOLENCE_INNER(7, "Burning Sand", 4880, 5352),
    BOLGIA_1(8, "Panderers and Seducers", 5392, 5496),
    BOLGIA_2(8, "Flatterers", 5536, 5640),
    BOLGIA_3(8, "Simoniacs", 5680, 5784),
    BOLGIA_4(8, "Sorcerers and False Prophets", 5824, 5928),
    BOLGIA_5(8, "Barrators", 5968, 6072),
    BOLGIA_6(8, "Hypocrites", 6112, 6216),
    BOLGIA_7(8, "Thieves", 6256, 6360),
    BOLGIA_8(8, "Fraudulent Counselors", 6400, 6504),
    BOLGIA_9(8, "Sowers of Discord", 6544, 6648),
    BOLGIA_10(8, "Falsifiers", 6688, 6864),
    CAINA(9, "Caina", 10256, 10536),
    ANTENORA(9, "Antenora", 10576, 10856),
    PTOLOMEA(9, "Ptolomea", 10896, 11176),
    JUDECCA(9, "Judecca", 11216, 11552);

    public static final int ROAD_Z = 8;
    public static final int STYX_WEST_EDGE = 2688, STYX_EAST_EDGE = 2944, STYX_WATER_Y = 46;
    static final int NEW_CAVERN = 384;
    static final int MALEBOLGE_X = 6912, MALEBOLGE_RADIUS = 1536, BOLGIA_WIDTH = 144;
    static final int COCYTUS_X = 11520, COCYTUS_RADIUS = 1280, ICE_BAND_WIDTH = 320;
    static final int DIS_GATE_X = 3104;

    private static final UnderworldRegion[] REGIONS = values();
    private static final UnderworldRegion[] CIRCLES = {
            LIMBO, LUST, GLUTTONY, GREED, WRATH, HERESY, VIOLENCE_OUTER, BOLGIA_1, CAINA
    };
    private static final int[] SLOPE_X = {
            384, 512, 1024, 1536, 2048, 2560, STYX_WEST_EDGE - 2, STYX_EAST_EDGE + 2,
            3072, 3328, 3840, 4352, 4864, 5376, 6912, 10240, 11520, 11570
    };
    private static final int[] SLOPE_Y = { 44, 62, 60, 56, 52, 50, 47, 47, 45, 43, 38, 35, 32, 28, 18, 16, 12, 8 };
    private static final Map<String, ChunkCoordinates> LANDMARKS = landmarks();
    private static final Map<String, int[]> STRUCTURES = structureSizes();

    public final int circle;
    public final String name;
    final int startX, gateX;

    UnderworldRegion(int circle, String name, int startX, int gateX) {
        this.circle = circle;
        this.name = name;
        this.startX = startX;
        this.gateX = gateX;
    }

    public static UnderworldRegion at(int x, int z) {
        if(x < 512) return LEGACY;
        if(x < 3072) return REGIONS[1 + (x - 512) / 512];
        if(x < 3328) return DIS;
        if(x < 5376) return REGIONS[7 + (x - 3328) / 512];
        if(x <= MALEBOLGE_X + MALEBOLGE_RADIUS) {
            int depth = MALEBOLGE_RADIUS - radialDistance(x, z, MALEBOLGE_X, MALEBOLGE_RADIUS, 8);
            return depth < 0 ? LEGACY : bolgia(Math.min(10, 1 + depth / BOLGIA_WIDTH));
        }
        if(x >= COCYTUS_X - COCYTUS_RADIUS && x <= COCYTUS_X + COCYTUS_RADIUS) {
            int depth = COCYTUS_RADIUS - radialDistance(x, z, COCYTUS_X, COCYTUS_RADIUS, 9);
            return depth < 0 ? LEGACY : cocytus(Math.min(4, 1 + depth / ICE_BAND_WIDTH));
        }
        return LEGACY;
    }

    public static UnderworldRegion circle(int index) {
        return index >= 1 && index <= CIRCLES.length ? CIRCLES[index - 1] : null;
    }

    public static UnderworldRegion ring(int index) {
        return indexed(VIOLENCE_OUTER, index, 3);
    }

    public static UnderworldRegion bolgia(int index) {
        return indexed(BOLGIA_1, index, 10);
    }

    public static UnderworldRegion cocytus(int index) {
        return indexed(CAINA, index, 4);
    }

    public boolean isCocytus() { return circle == 9; }

    private static UnderworldRegion indexed(UnderworldRegion first, int index, int count) {
        return index >= 1 && index <= count ? REGIONS[first.ordinal() + index - 1] : null;
    }

    public ChunkCoordinates arrival() { return this == LEGACY ? locate("acheron") : road(startX); }

    public ChunkCoordinates gate() { return this == LEGACY ? locate("acheron_gate") : road(gateX); }

    public static ChunkCoordinates locate(String structure) {
        if(structure == null) return null;
        ChunkCoordinates location = LANDMARKS.get(structure.toLowerCase(Locale.ROOT).replace(' ', '_'));
        return location == null ? null : new ChunkCoordinates(location.posX, location.posY, location.posZ);
    }

    public static Collection<String> structures() { return LANDMARKS.keySet(); }

    public static Collection<String> buildableStructures() { return STRUCTURES.keySet(); }

    static boolean containsStructure(String key, int x, int z) {
        ChunkCoordinates center = LANDMARKS.get(key);
        int[] size = STRUCTURES.get(key);
        return Math.abs(x - center.posX) <= size[0] && Math.abs(z - center.posZ) <= size[1];
    }

    private static Map<String, int[]> structureSizes() {
        Map<String, int[]> sizes = new LinkedHashMap<>();
        sizes.put("acheron_landing", new int[]{8, 8});
        sizes.put("acheron_gate", new int[]{3, 9});
        sizes.put("limbo_castle", new int[]{106, 106});
        sizes.put("judgment", new int[]{14, 8});
        sizes.put("wind_shelter", new int[]{7, 7});
        sizes.put("treasury", new int[]{32, 29});
        sizes.put("styx_west", new int[]{9, 11});
        sizes.put("styx_east", new int[]{9, 11});
        sizes.put("city_of_dis", new int[]{139, 109});
        sizes.put("dis_gate", new int[]{17, 13});
        sizes.put("burning_tombs", new int[]{40, 22});
        sizes.put("phlegethon", new int[]{90, 25});
        sizes.put("burning_shelter", new int[]{8, 8});
        sizes.put("geryon_ledge", new int[]{40, 31});
        sizes.put("giants_well", new int[]{50, 44});
        sizes.put("lucifer", new int[]{25, 26});
        sizes.put("escape", new int[]{15, 9});
        return Collections.unmodifiableMap(sizes);
    }

    /** Requests all pieces of a core landmark through the normal chunk provider. */
    public static boolean generateStructure(WorldServer world, String structure) {
        if(structure == null || !(world.provider instanceof WorldProviderUnderworld)) return false;
        String key = structure.toLowerCase(Locale.ROOT).replace(' ', '_');
        int[] size = STRUCTURES.get(key);
        if(size == null) return false;
        ChunkCoordinates center = LANDMARKS.get(key);
        for(int cx = (center.posX - size[0]) >> 4; cx <= (center.posX + size[0]) >> 4; cx++) {
            for(int cz = (center.posZ - size[1]) >> 4; cz <= (center.posZ + size[1]) >> 4; cz++) {
                world.theChunkProviderServer.loadChunk(cx, cz);
            }
        }
        return true;
    }

    private static Map<String, ChunkCoordinates> landmarks() {
        Map<String, ChunkCoordinates> landmarks = new LinkedHashMap<>();
        landmarks.put("acheron", new ChunkCoordinates(-11, 63, ROAD_Z));
        landmarks.put("acheron_landing", new ChunkCoordinates(43, 63, ROAD_Z));
        landmarks.put("acheron_gate", new ChunkCoordinates(51, 65, ROAD_Z + 3));
        landmarks.put("limbo_castle", road(768));
        landmarks.put("judgment", road(990));
        landmarks.put("wind_shelter", road(1136));
        landmarks.put("cerberus", road(1800));
        landmarks.put("plutus", road(2096));
        landmarks.put("treasury", road(2304));
        landmarks.put("styx_west", road(STYX_WEST_EDGE - 2));
        landmarks.put("styx_east", road(STYX_EAST_EDGE + 2));
        landmarks.put("city_of_dis", road(3168));
        landmarks.put("dis_gate", road(DIS_GATE_X - 8));
        landmarks.put("dis_gate_far", road(DIS_GATE_X + 9));
        landmarks.put("burning_tombs", road(3584));
        landmarks.put("minotaur", road(3888));
        landmarks.put("phlegethon", road(4054));
        landmarks.put("nessus", road(4054));
        landmarks.put("phlegethon_far", road(4140));
        landmarks.put("harpy_forest", road(4608));
        landmarks.put("burning_shelter", road(5088));
        landmarks.put("capaneus", road(5120));
        landmarks.put("geryon_ledge", VIOLENCE_INNER.gate());
        landmarks.put("geryon", road(5340));
        landmarks.put("malebolge", BOLGIA_1.arrival());
        landmarks.put("malacoda", road(6024));
        landmarks.put("giants_well", road(6832));
        landmarks.put("antaeus", road(6832));
        landmarks.put("antaeus_descent", road(6852));
        landmarks.put("cocytus", CAINA.arrival());
        landmarks.put("lucifer", road(COCYTUS_X));
        landmarks.put("escape", JUDECCA.gate());
        for(UnderworldRegion region : REGIONS) if(region != LEGACY) {
            landmarks.putIfAbsent(region.name.toLowerCase(Locale.ROOT).replace(' ', '_'), region.arrival());
        }
        return Collections.unmodifiableMap(landmarks);
    }

    private static ChunkCoordinates road(int x) { return new ChunkCoordinates(x, floorOfRoad(x) + 1, ROAD_Z); }

    public static boolean beyondDisGate(double x) { return x >= DIS_GATE_X + 1; }

    public static boolean setDisGate(World world, boolean open) { return WorldProviderUnderworld.setDisGate(world, open); }

    public static boolean isLegacyTerritory(int x) { return x < 512; }

    public static int floorOfRoad(int x) {
        if(x <= SLOPE_X[0]) return SLOPE_Y[0];
        for(int i = 1; i < SLOPE_X.length; i++) if(x <= SLOPE_X[i]) {
            int run = SLOPE_X[i] - SLOPE_X[i - 1];
            return SLOPE_Y[i - 1] + (SLOPE_Y[i] - SLOPE_Y[i - 1]) * (x - SLOPE_X[i - 1]) / run;
        }
        return SLOPE_Y[SLOPE_Y.length - 1];
    }

    public static boolean isProtected(int x, int y, int z) {
        if(UnderworldTerrain.protectedShore(x, y, z)) return true;
        if(x == 51 && z == ROAD_Z + 3 && y >= 63 && y <= 69) return true;
        if(x < NEW_CAVERN || Math.abs(z - ROAD_Z) > 7) return false;
        UnderworldRegion region = at(x, z);
        int floor = floorOfRoad(x);
        if(y < floor - 1 || y > floor + 8) return false;
        if(x >= DIS_GATE_X - 1 && x <= DIS_GATE_X + 1) return true;
        return region != LEGACY && (Math.abs(x - region.startX) <= 4 || Math.abs(x - region.gateX) <= 5)
                || Math.abs(x - STYX_WEST_EDGE) <= 4 || Math.abs(x - STYX_EAST_EDGE) <= 4
                || Math.abs(x - COCYTUS_X) <= 28;
    }

    int halfWidth() {
        return width(circle);
    }

    private static int width(int circle) {
        if(circle < 1) return 96;
        return UnderworldConfig.circleSizes[circle - 1] / 2;
    }

    static int radialDistance(int x, int z, int center, int radius, int circle) {
        int scaledZ = (int) ((long) Math.abs(z - ROAD_Z) * radius / width(circle));
        return Math.max(Math.abs(x - center), scaledZ);
    }
}
