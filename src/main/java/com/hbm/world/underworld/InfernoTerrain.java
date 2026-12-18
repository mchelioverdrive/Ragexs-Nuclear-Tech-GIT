package com.hbm.world.underworld;

import com.hbm.blocks.ModBlocks;
import com.hbm.config.UnderworldConfig;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import java.util.Arrays;

import static com.hbm.world.underworld.UnderworldRegion.*;
import static com.hbm.world.underworld.WorldProviderUnderworld.*;

/** Builds the cavern and all structure slices from world coordinates, without reading adjacent chunks. */
final class InfernoTerrain {
    static final int ROAD_WIDTH = 3;
    // The sixth bridge is broken. Its lit transverse paths reach the adjacent intact span.
    static final int DETOUR_WEST = 6132, DETOUR_EAST = 6196, DETOUR_Z = ROAD_Z + 24;
    private static final int BROKEN_WEST = 6154, BROKEN_EAST = 6182;
    private static final int BLOOD_WEST = 4064, BLOOD_EAST = 4128;
    private static final int CASTLE_X = 768, DIS_CENTER_X = 3200;
    private final long seed;

    InfernoTerrain(long seed) { this.seed = seed; }

    void build(Column col, int offset, int x, int z, UnderworldRegion region, boolean gateOpen, boolean legacyPassages) {
        col.offset = offset;
        int distanceToRoad = Math.abs(z - ROAD_Z);
        int roadFloor = floorOfRoad(x);
        if(region == LEGACY && (x >= 512 || distanceToRoad > 10)
                || region.circle > 0 && region.circle < 8 && distanceToRoad > region.halfWidth()) {
            col.fill(0, 256, Blocks.stone);
            col.set(0, Blocks.bedrock);
            col.set(255, Blocks.bedrock);
            return;
        }

        int stone = region == DIS ? 9 : Math.max(0, region.circle - 1);
        col.stone = stone;
        int lift = (int) Math.round(field(x, z, 48) * 9 + field(x, z, 13) * 3);
        int floor = roadFloor + lift;
        int roof = Math.min(210, roadFloor + 58 + (int) (field(x + 211, z, 56) * 16));
        int liquidY = 0;
        Block surface = cavernStone;
        Block liquid = null;
        int trenchDepth = -1;

        if(region.circle == 8) {
            int radial = radialDistance(x, z, MALEBOLGE_X, MALEBOLGE_RADIUS, 8);
            int depth = MALEBOLGE_RADIUS - radial;
            int segment = Math.min(9, depth / BOLGIA_WIDTH);
            trenchDepth = Math.min(14, Math.min(depth - segment * BOLGIA_WIDTH, (segment + 1) * BOLGIA_WIDTH - depth));
            floor = floorOfRoad(MALEBOLGE_X - radial) + (trenchDepth < 2 ? 7 : -Math.max(0, trenchDepth)) + lift / 2;
            roof = 88 + (int) (field(x, z + 499, 37) * 18);
        }
        if(region.circle == 9) {
            int radial = radialDistance(x, z, COCYTUS_X, COCYTUS_RADIUS, 9);
            floor = floorOfRoad(COCYTUS_X - radial) + lift / 2;
            roof = 82 + (int) (field(x + 491, z, 44) * 16);
            surface = Blocks.packed_ice;
        }

        switch(region) {
            case LEGACY:
                floor = roadFloor;
                roof = floor + 8;
                break;
            case LIMBO:
                floor = roadFloor + lift / 2;
                surface = Blocks.grass;
                int river = 635 + (int) (field(0, z, 74) * 23);
                if(Math.abs(x - river) < 9) {
                    floor = roadFloor - 4 - Math.max(0, 4 - Math.abs(x - river));
                    liquidY = roadFloor - 2;
                    liquid = riverWater;
                    surface = Blocks.gravel;
                }
                break;
            case LUST:
                double ridge = Math.abs(field(x + 211, z, 87));
                double ravine = Math.abs(field(x, z - 109, 47));
                floor = roadFloor + (int) (ridge * 29) - (ravine < 0.14 ? 20 : 3) + lift / 2;
                break;
            case GLUTTONY:
                floor = roadFloor - 3 + lift / 3;
                surface = floor <= roadFloor - 2 ? mud : Blocks.snow;
                if(floor < roadFloor - 3) {
                    liquid = riverWater;
                    liquidY = roadFloor - 3;
                }
                break;
            case GREED:
                surface = lift > -6 ? Blocks.gravel : cavernStone;
                floor = roadFloor + lift - 3;
                break;
            case WRATH:
                int bend = distanceToRoad <= 14 ? 0 : (int) (field(0, z - 600, 91) * 29);
                int bank = Math.min(x - (STYX_WEST_EDGE + bend), STYX_EAST_EDGE + bend - 1 - x);
                floor = Math.min(49, STYX_WATER_Y - 2 + lift / 2);
                surface = floor < STYX_WATER_Y ? mud : Blocks.soul_sand;
                if(bank >= 0) {
                    floor = STYX_WATER_Y - 4 - Math.min(12, bank / 3) + lift / 4;
                    surface = mud;
                }
                if(floor < STYX_WATER_Y) {
                    liquidY = STYX_WATER_Y;
                    liquid = riverWater;
                }
                break;
            case DIS:
                floor = roadFloor + lift / 3;
                surface = Blocks.nether_brick;
                break;
            case HERESY:
                surface = Math.abs(lift) <= 4 ? Blocks.netherrack : cavernStone;
                if(x > 3744) floor -= (x - 3744) / 7;
                break;
            case VIOLENCE_OUTER:
                int course = distanceToRoad <= 20 ? 0 : (int) (field(233, z, 64) * 21);
                int bankDepth = Math.min(x - (BLOOD_WEST + course), BLOOD_EAST + course - 1 - x);
                if(bankDepth >= 0) {
                    floor = 33 - Math.min(12, bankDepth / 2) + lift / 4;
                    liquidY = 34;
                    liquid = blood;
                    surface = Blocks.nether_brick;
                }
                break;
            case VIOLENCE_MIDDLE:
                floor = roadFloor + lift / 2;
                surface = Blocks.dirt;
                break;
            case VIOLENCE_INNER:
                floor = roadFloor + lift / 2;
                surface = Blocks.sand;
                break;
            case BOLGIA_1:
                floor += 5 - Math.floorMod(x + z, 14) / 2;
                break;
            case BOLGIA_2:
            case BOLGIA_5:
            case BOLGIA_10:
                if(trenchDepth >= 10 && (region != BOLGIA_10 || lift < 0)) {
                    liquidY = Math.max(floor + 1, floorOfRoad(x) - 6);
                    liquid = region == BOLGIA_5 ? pitch : sewage;
                    surface = region == BOLGIA_5 ? Blocks.obsidian : mud;
                }
                break;
            case BOLGIA_3:
                surface = Blocks.netherrack;
                if(trenchDepth > 3 && gridDistance(x, z, 9) <= 1) floor -= 7;
                break;
            case BOLGIA_4:
                surface = lift < -2 ? Blocks.mycelium : cavernStone;
                break;
            case BOLGIA_6:
                if(gridDistance(x, z, 18) >= 6) floor += 4;
                surface = lift > 3 ? Blocks.hardened_clay : cavernStone;
                break;
            case BOLGIA_7:
                roof = Math.max(floor + 14, 45 + lift * 2);
                surface = Blocks.obsidian;
                break;
            case BOLGIA_8:
                surface = Blocks.nether_brick;
                break;
            case BOLGIA_9:
                if(gridDistance(x, z, 23) < 5) floor -= 3;
                surface = lift > 0 ? Blocks.gravel : Blocks.soul_sand;
                break;
            case CAINA:
                if(lift > 4) surface = Blocks.snow;
                break;
            case ANTENORA:
                if(lift > 3) floor += lift;
                break;
            case PTOLOMEA:
                if(Math.abs(field(x - 400, z, 28)) < 0.08) { floor -= 7; surface = Blocks.ice; }
                break;
            case JUDECCA:
                if(lift < -4) { floor -= 4; surface = Blocks.ice; }
                break;
        }

        boolean styx = region == WRATH && x >= STYX_WEST_EDGE && x < STYX_EAST_EDGE && distanceToRoad <= 14;
        boolean phlegethon = region == VIOLENCE_OUTER && x >= BLOOD_WEST && x < BLOOD_EAST && distanceToRoad <= 20;
        boolean fraudCliff = x >= 5358 && x <= 5382;
        int detourDistance = legacyPassages ? Integer.MAX_VALUE : detourDistance(x, z);
        boolean broken = !legacyPassages && region == BOLGIA_6 && x >= BROKEN_WEST && x <= BROKEN_EAST;
        boolean bridge = distanceToRoad <= ROAD_WIDTH && !broken || region.circle == 8 && Math.abs(x - MALEBOLGE_X) <= ROAD_WIDTH
                || region == BOLGIA_6 && detourDistance <= ROAD_WIDTH;
        boolean road = bridge && !styx && !phlegethon && !fraudCliff;
        boolean dock = region == WRATH && distanceToRoad <= 10 && Math.min(Math.abs(x - STYX_WEST_EDGE + 5), Math.abs(x - STYX_EAST_EDGE - 4)) <= 4;
        boolean assembly = region == JUDECCA && Math.abs(x - COCYTUS_X) <= 21 && distanceToRoad <= 15
                || region == BOLGIA_10 && Math.abs(x - 6839) <= 22 && distanceToRoad <= 15
                || region == GLUTTONY && Math.abs(x - 1800) <= 10 && distanceToRoad <= 9
                || region == LIMBO && Math.abs(x - 990) <= 6 && distanceToRoad <= 6;

        if(fraudCliff) floor = Math.min(floor, 5 + Math.max(0, Math.abs(x - 5370) - 8));
        if(road || dock || assembly) {
            floor = roadFloor;
            if(region.circle == 8 && x >= MALEBOLGE_X) floor = floorOfRoad(MALEBOLGE_X - radialDistance(x, z, MALEBOLGE_X, MALEBOLGE_RADIUS, 8));
            surface = dock ? Blocks.planks : region.circle == 9 ? Blocks.packed_ice : Blocks.stonebrick;
            liquid = null;
        }

        floor = Math.max(3, floor);
        roof = Math.min(240, Math.max(floor + 10, roof));
        col.set(0, Blocks.bedrock);
        col.rock(1, floor);
        col.surface(floor, surface);
        col.rock(roof, 255);
        col.set(255, Blocks.bedrock);
        if(liquid != null && liquidY >= floor + 1) col.fill(floor + 1, liquidY + 1, liquid);

        if(road && region.circle == 8 && trenchDepth >= 4 && !assembly) {
            // Keep the trench visible beneath the bridge except at its piers and approaches.
            if(Math.floorMod(distanceToRoad <= ROAD_WIDTH ? x : z, 24) > 2) {
                col.fill(Math.max(3, floor - 12), floor - 2, null);
            }
        }
        if(road && distanceToRoad == ROAD_WIDTH && Math.floorMod(x, region.circle == 9 ? 44 : 24) == 0) {
            col.set(floor, Blocks.glowstone);
        }
        if(road && detourDistance == 0 && (Math.floorMod(x - DETOUR_WEST, 8) == 0 && Math.floorMod(z - ROAD_Z, 8) == 0)) {
            col.set(floor, Blocks.glowstone);
        }
        if(region == LEGACY) return;

        if(!road && !dock && !assembly) detail(col, region, x, z, floor, liquid, lift, trenchDepth);
        if(dock && distanceToRoad == 6 && (x == STYX_WEST_EDGE - 3 || x == STYX_EAST_EDGE + 2)) {
            col.set(floor + 1, Blocks.fence);
            col.set(floor + 2, Blocks.glowstone);
        }

        switch(region) {
            case LIMBO: castle(col, x, z, floor, roadFloor); break;
            case DIS: city(col, x, z, floor, roadFloor, gateOpen, legacyPassages); break;
            case GREED:
                if(Math.abs(x - UnderworldGreed.TREASURY_X) <= 32 && distanceToRoad <= 29) treasury(col, x, z, roadFloor);
                else if(UnderworldGreed.generatesDeposits()) waysideTreasure(col, x, z, roadFloor);
                break;
            case HERESY: if(Math.abs(x - 3584) <= 40 && distanceToRoad <= 22) cemetery(col, x, z, floor); break;
            case VIOLENCE_OUTER: phlegethon(col, x, z, floor, roadFloor); break;
            case BOLGIA_10: giantsWell(col, x, z, floor, roadFloor); break;
            case JUDECCA: icePassage(col, x, z, roadFloor); break;
            default: break;
        }

        if(distanceToRoad <= 6 && (Math.abs(x - 1136) <= 6 || Math.abs(x - 5088) <= 6)) {
            int center = region == LUST ? 1136 : 5088;
            roofShelter(col, Math.abs(x - center), distanceToRoad, roadFloor, 6);
        }
        if(Math.abs(x - region.gateX) <= 2 && distanceToRoad <= 5) arch(col, x, z, region.gateX, roadFloor);
        if(Math.abs(x - region.startX) <= 3 && distanceToRoad <= 3) {
            col.set(roadFloor, distanceToRoad == 3 ? Blocks.glowstone : Blocks.bedrock);
            col.fill(roadFloor + 1, roadFloor + 5, null);
        }
        if(region.circle < 8) cavernPassage(col, x, distanceToRoad, roadFloor, floor, roof);
        if(!legacyPassages && region == BOLGIA_6 && distanceToRoad <= ROAD_WIDTH
                && (x == BROKEN_WEST - 1 || x == BROKEN_EAST + 1)) {
            col.set(roadFloor + 1, Blocks.nether_brick_fence);
        }
    }

    private static int detourDistance(int x, int z) {
        if(x < DETOUR_WEST - ROAD_WIDTH || x > DETOUR_EAST + ROAD_WIDTH || z < ROAD_Z - ROAD_WIDTH || z > DETOUR_Z + ROAD_WIDTH)
            return Integer.MAX_VALUE;
        int connectors = Math.min(Math.abs(x - DETOUR_WEST), Math.abs(x - DETOUR_EAST));
        return Math.min(connectors, Math.abs(z - DETOUR_Z));
    }

    private void detail(Column col, UnderworldRegion region, int x, int z, int floor, Block liquid, int lift, int trenchDepth) {
        if(liquid != null) return;
        if(region == LIMBO || region == VIOLENCE_MIDDLE) {
            tree(col, region, x, z);
            return;
        }
        if(region == GLUTTONY && lift > 1 && (hash(x, z) & 3) == 0) col.set(floor + 1, Blocks.snow_layer);
        if(region == BOLGIA_3 && trenchDepth > 3 && gridDistance(x, z, 9) == 2 && (hash(x, z) & 7) == 0) {
            col.set(floor + 1, eternalFire);
        }
        if(region == BOLGIA_8 && gridDistance(x, z, 10) == 0) col.set(floor + 1, eternalFire);
        if(region == ANTENORA && lift > 4 && gridDistance(x, z, 13) < 3) {
            col.fill(floor + 1, floor + 10 - 2 * gridDistance(x, z, 13), Blocks.packed_ice);
        }
        int grid = region == HERESY ? 16 : region == LUST || region == VIOLENCE_INNER ? 39 : 34;
        int gx = cellCenter(x, grid), gz = cellCenter(z, grid);
        int dx = Math.abs(x - gx), dz = Math.abs(z - gz);
        int dist = Math.max(dx, dz);
        if(dist > 5 || Math.abs(gz - ROAD_Z) < 10 || !selected(gx, gz)) return;

        switch(region) {
            case LUST: case GLUTTONY: case VIOLENCE_INNER:
                if(dist <= 4) roofShelter(col, dx, dz, floor, 4);
                break;
            case GREED: case DIS: case BOLGIA_9: case BOLGIA_10:
                ruin(col, x, z, floor, dx, dz, (int) (hash(gx, gz) & 3));
                break;
            case HERESY:
                tomb(col, floor, dx, dz);
                break;
            case BOLGIA_1: case BOLGIA_6:
                if(dz == 4) col.rock(floor + 1, floor + 5);
                break;
            case CAINA: case PTOLOMEA: case JUDECCA:
                if(dist >= 2) col.fill(floor + 1, floor + dist - 1, Blocks.packed_ice);
                break;
            default: break;
        }
    }

    private void tree(Column col, UnderworldRegion region, int x, int z) {
        boolean leafy = region == LIMBO;
        int gap = leafy ? 13 : 7;
        int gx = cellCenter(x, gap), gz = cellCenter(z, gap);
        int dx = x - gx, dz = z - gz;
        long detail = hash(gx, gz);
        if((detail & (leafy ? 3 : 7)) == 0 || Math.abs(gz - ROAD_Z) <= 6 || at(gx, gz) != region) return;
        if(leafy && (field(gx, gz, 89) < -0.22 || Math.abs(gx - 768) <= 114 && Math.abs(gz - ROAD_Z) <= 114)) return;
        if(leafy && Math.abs(gx - (635 + (int) (field(0, gz, 74) * 23))) < 12) return;
        int lift = (int) Math.round(field(gx, gz, 48) * 9 + field(gx, gz, 13) * 3);
        int base = floorOfRoad(gx) + lift / 2;
        int height = 5 + (int) (detail & 3);
        if(dx == 0 && dz == 0) {
            for(int y = base + 1; y <= base + height; y++) col.set(y, leafy ? Blocks.log : Blocks.log2, 1);
        } else if(leafy && Math.abs(dx) + Math.abs(dz) <= 4) {
            for(int y = base + height - 2; y <= base + height + 1; y++) col.set(y, Blocks.leaves, 5);
        } else if(!leafy && (dx == 0 || dz == 0) && Math.abs(dx) + Math.abs(dz) <= 2) {
            col.set(base + height - 2 + (int) (hash(x, z) & 1), Blocks.log2, dx == 0 ? 9 : 5);
        }
    }

    private void castle(Column col, int x, int z, int floor, int roadFloor) {
        int dx = Math.abs(x - CASTLE_X), dz = Math.abs(z - ROAD_Z);
        if(LIMBO.halfWidth() < 118) dz = dz * 118 / LIMBO.halfWidth();
        int distance = Math.max(dx, dz);
        if(distance > 106) return;
        for(int wall = 0; wall < 7; wall++) {
            int radius = 34 + wall * 12;
            if(distance != radius && distance != radius - 1) continue;
            boolean tower = Math.min(dx, dz) >= radius - 5 || Math.abs((dx == distance ? dz : dx) - radius / 2) <= 2;
            int base = Math.min(floor, roadFloor) - 4;
            int top = roadFloor + (tower ? 12 : 7) + (Math.floorMod(x + z, 3) == 0 ? 1 : 0);
            if(dz > 4 && dx > 4) col.fill(base, top, Blocks.stonebrick);
            else col.fill(roadFloor + 5, top, Blocks.stonebrick);
            if(tower && (dx + dz) % 4 == 0) col.set(top - 1, Blocks.glowstone);
        }
        if(dx > 22 || dz > 20) return;
        col.fill(roadFloor - 3, roadFloor + 1, Blocks.stonebrick);
        int distanceFromWall = Math.min(22 - dx, 20 - dz);
        if(distanceFromWall < 2) {
            if(dz > 4 || dx < 20) col.fill(roadFloor + 1, roadFloor + 24, Blocks.stonebrick);
            else col.fill(roadFloor + 7, roadFloor + 24, Blocks.stonebrick);
            if(Math.floorMod(x + z, 5) == 0 && (dz > 5 || dx < 18)) {
                col.fill(roadFloor + 11, roadFloor + 16, Blocks.stained_glass_pane);
            }
        }
        if(distanceFromWall >= 2) {
            col.set(roadFloor + 11, Blocks.stonebrick);
            col.set(roadFloor + 23, Blocks.stonebrick);
            if((dx == 10 || dx == 18) && dz == 10) col.fill(roadFloor + 1, roadFloor + 11, Blocks.quartz_block);
            if(dx % 5 == 0 && dz % 5 == 0) col.set(roadFloor + 10, Blocks.glowstone);
        }
    }

    private void city(Column col, int x, int z, int floor, int roadFloor, boolean gateOpen, boolean legacyPassages) {
        int dx = Math.abs(x - DIS_CENTER_X), dz = Math.abs(z - ROAD_Z);
        int halfWidth = Math.min(104, DIS.halfWidth() - 12);
        boolean wall = dx <= 96 && dz <= halfWidth && (dx >= 93 || dz >= halfWidth - 3);
        boolean tower = dx >= 89 && dx <= 101 && Math.abs(Math.floorMod(dz + 13, 26) - 13) <= 4
                || dz >= halfWidth - 4 && dz <= halfWidth + 4 && Math.abs(Math.floorMod(dx + 16, 32) - 16) <= 4;
        if(wall || tower) {
            int top = roadFloor + (tower ? 30 : 22);
            int bottom = roadFloor - 9;
            if(dz <= 4 && Math.abs(x - DIS_GATE_X) <= 7) {
                col.fill(roadFloor + 8, top, Blocks.nether_brick);
                if(x == DIS_GATE_X && !gateOpen) col.fill(roadFloor + 1, roadFloor + 8, Blocks.iron_bars);
            } else if(dz <= 4 && x >= (legacyPassages ? 3293 : DIS_CENTER_X + 89)) {
                col.fill(roadFloor + 8, top, Blocks.nether_brick);
            } else {
                col.fill(Math.min(floor, bottom), top, Blocks.nether_brick);
                if(dz <= 7 && dx >= 93) col.fill(roadFloor + 1, roadFloor + 12, Blocks.iron_block);
            }
            if(Math.floorMod(x + z, 3) == 0) col.set(top, Blocks.nether_brick);
            if(Math.floorMod(x + z, 11) == 0) col.set(top + 1, eternalFire);
            if(dz == 5 && x == DIS_GATE_X) col.set(roadFloor + 7, Blocks.lit_redstone_lamp);
        }
    }

    private void treasury(Column col, int x, int z, int floor) {
        int dx = Math.abs(x - UnderworldGreed.TREASURY_X), dz = Math.abs(z - ROAD_Z);
        col.set(floor, Blocks.stonebrick);
        if((dx >= 29 && dz > 5 || dz >= 26) && (dx + dz) % 7 != 0) {
            col.fill(floor + 1, floor + 8 + (int) (hash(x, z) & 3), Blocks.stonebrick);
        }
        if(dz == 7 || dz == 23) col.set(floor + 1, Blocks.iron_bars);
        if(dx % 10 == 0 && dz >= 9 && dz % 9 == 0) col.fill(floor + 1, floor + 12, Blocks.quartz_block);
        if(dx == 0 && dz >= 7 && dz <= 13) {
            if(UnderworldGreed.generatesDeposits()) {
                for(int y = floor + 1; y < floor + 5; y++) col.set(y, UnderworldGreed.deposit, 1);
            } else {
                col.fill(floor + 1, floor + 5, Blocks.gold_block);
            }
        }
    }

    private void waysideTreasure(Column col, int x, int z, int floor) {
        int center = cellCenter(x, 32), dx = Math.abs(x - center), dz = Math.abs(z - ROAD_Z);
        if(center < 2144 || center > 2496 || dx > 3 || dz < 4 || dz > 10) return;
        int bank = z > ROAD_Z ? 1 : -1;
        long site = hash(center, ROAD_Z + bank * 8);
        if(Math.floorMod(site, 100L) >= UnderworldConfig.greedDepositDensity) return;
        col.fill(floor - 2, floor + 1, Blocks.stonebrick);
        col.fill(floor + 1, floor + 6, null);
        if(dx == 0 && dz == 7 || dx <= 1 && dz == 8) {
            col.set(floor + 1, UnderworldGreed.deposit, 1);
            if(dx == 0 && dz == 8) col.set(floor + 2, UnderworldGreed.deposit, 1);
        }
        if((site & 1) == 0 && (dz == 10 || dx == 3 && dz >= 7)) {
            col.fill(floor + 1, floor + 4, Blocks.stonebrick);
            if(dx == 3 && dz == 7) col.set(floor + 4, Blocks.glowstone);
        }
    }

    private void cemetery(Column col, int x, int z, int floor) {
        if(Math.abs(z - ROAD_Z) <= 4) return;
        tomb(col, floor, Math.abs(x - cellCenter(x, 9)), Math.abs(z - cellCenter(z, 9)));
        if((x == 3545 || x == 3623) && Math.abs(z - ROAD_Z) == 8) {
            col.fill(floor + 1, floor + 11, Blocks.quartz_block);
            col.set(floor + 11, eternalFire);
        }
    }

    private void tomb(Column col, int floor, int dx, int dz) {
        if(dx > 2 || dz > 3) return;
        if(dx == 2 || dz == 3) {
            col.fill(floor + 1, floor + 3, Blocks.nether_brick);
            if(dx == 2 && dz == 0) col.set(floor + 3, eternalFire);
        } else if(dx == 0 && dz == 0) {
            col.set(floor + 3, Blocks.nether_brick);
        }
    }

    private void phlegethon(Column col, int x, int z, int floor, int roadFloor) {
        int dz = Math.abs(z - ROAD_Z);
        if((Math.abs(x - BLOOD_WEST + 7) <= 5 || Math.abs(x - BLOOD_EAST - 7) <= 5) && Math.abs(dz - 14) <= 5) {
            col.fill(Math.min(floor, roadFloor), roadFloor + 6, Blocks.nether_brick);
            if(Math.abs(dz - 14) == 5) col.set(roadFloor + 6, Blocks.nether_brick_fence);
        }
        if(x >= BLOOD_WEST && x < BLOOD_EAST && Math.abs(dz - 18) <= 1 && x % 8 < 3) col.set(34, ModBlocks.basalt);
    }

    private void giantsWell(Column col, int x, int z, int floor, int roadFloor) {
        int dx = x - 6832, dz = z - ROAD_Z;
        int scaledZ = dz * 3 / 2;
        int distanceSq = dx * dx + scaledZ * scaledZ;
        if(distanceSq > 39 * 39 || Math.abs(dz) <= 14) return;
        if(distanceSq > 35 * 35) {
            col.fill(Math.min(floor, roadFloor) - 2, roadFloor + 5, Blocks.stonebrick);
            if(Math.floorMod(x + z, 9) == 0) col.set(roadFloor + 5, Blocks.glowstone);
        } else {
            col.fill(3, roadFloor + 1, null);
            if(distanceSq < 31 * 31 && Math.floorMod(x, 11) == 0) col.set(2, eternalFire);
        }
    }

    private void icePassage(Column col, int x, int z, int floor) {
        int dz = Math.abs(z - ROAD_Z);
        if(x < COCYTUS_X + 23 || x > COCYTUS_X + 49 || dz > 8) return;
        if(dz >= 4) col.fill(floor + 1, floor + 7, Blocks.packed_ice);
        else col.fill(floor + 5, floor + 8, Blocks.packed_ice);
        if(dz == 3 && Math.floorMod(x, 9) == 0) col.set(floor + 4, Blocks.glowstone);
    }

    private void arch(Column col, int x, int z, int gate, int floor) {
        int distance = Math.abs(z - ROAD_Z);
        if(x == gate && distance == 0) col.set(floor, Blocks.glowstone);
        if(distance >= 4) col.rock(floor + 1, floor + 8);
        if(distance < 4) col.rock(floor + 6, floor + 8);
        if(distance == 3 && x == gate) col.set(floor + 5, Blocks.glowstone);
    }

    private void roofShelter(Column col, int dx, int dz, int floor, int radius) {
        if(dz == radius || dx == radius && dz > 1) col.rock(floor + 1, floor + 5);
        col.rock(floor + 5, floor + 7);
    }

    private void cavernPassage(Column col, int x, int distance, int roadFloor, int localFloor, int roof) {
        if(x < 1022 || x > 4866) return;
        int remainder = Math.floorMod(x < 3200 ? x : x + 256, 512);
        if(remainder > 2 && remainder < 510) return;
        if(distance <= 4) {
            col.rock(roadFloor + 8, roof);
            return;
        }
        col.rock(Math.min(roadFloor, localFloor), roof);
    }

    private void ruin(Column col, int x, int z, int floor, int dx, int dz, int variation) {
        if(dx < 4 && dz < 4) return;
        if(dx == 4 && dz == 4 || (hash(x, z) & 3) == 0) col.rock(floor + 1, floor + 3 + variation);
    }

    private boolean selected(int gx, int gz) { return Math.floorMod(hash(gx, gz), 100L) < UnderworldConfig.structureDensity; }
    private static int cellCenter(int coordinate, int grid) { return Math.floorDiv(coordinate, grid) * grid + grid / 2; }
    private static int gridDistance(int x, int z, int grid) { return Math.max(Math.abs(x - cellCenter(x, grid)), Math.abs(z - cellCenter(z, grid))); }

    private double field(int x, int z, int size) {
        int gx = Math.floorDiv(x, size), gz = Math.floorDiv(z, size);
        double fx = smooth(Math.floorMod(x, size) / (double) size), fz = smooth(Math.floorMod(z, size) / (double) size);
        return mix(mix(sample(gx, gz), sample(gx + 1, gz), fx), mix(sample(gx, gz + 1), sample(gx + 1, gz + 1), fx), fz);
    }

    private double sample(int x, int z) { return (hash(x, z) & 1023) / 511.5 - 1; }
    private static double smooth(double t) { return t * t * (3 - 2 * t); }
    private static double mix(double a, double b, double t) { return a + (b - a) * t; }

    private long hash(int x, int z) {
        long value = seed ^ x * 341873128712L ^ z * 132897987541L;
        value = (value ^ value >>> 33) * 0xff51afd7ed558ccdL;
        return value ^ value >>> 33;
    }

    static final class Column {
        private final Block[] blocks;
        private final byte[] metadata;
        int offset, stone;

        Column(Block[] blocks, byte[] metadata) {
            this.blocks = blocks;
            this.metadata = metadata;
        }

        void set(int y, Block block) { set(y, block, 0); }

        void set(int y, Block block, int meta) {
            blocks[offset + y] = block;
            metadata[offset + y] = (byte) meta;
        }

        void fill(int bottom, int end, Block block) {
            if(end <= bottom) return;
            Arrays.fill(blocks, offset + bottom, offset + end, block);
            Arrays.fill(metadata, offset + bottom, offset + end, (byte) 0);
        }

        void rock(int bottom, int end) {
            if(end <= bottom) return;
            Arrays.fill(blocks, offset + bottom, offset + end, cavernStone);
            Arrays.fill(metadata, offset + bottom, offset + end, (byte) stone);
        }

        void surface(int y, Block block) { set(y, block, block == cavernStone ? stone : block == Blocks.dirt ? 2 : 0); }
    }
}
