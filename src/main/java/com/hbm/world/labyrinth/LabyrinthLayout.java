package com.hbm.world.labyrinth;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/** Seeded graph shared by terrain, Ariadne's thread and the Minotaur. Cells are exactly one chunk. */
final class LabyrinthLayout {
    static final int SIZE = 8, CENTER = 8, EDGE_FLOOR = 48;
    static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
    static final int NO_STEP = -1;
    final int sealX, sealZ;
    private final long seed;
    private final Map<Long, byte[]> sections = new LinkedHashMap<Long, byte[]>(64, 0.75F, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Long, byte[]> entry) { return size() > 64; }
    };

    LabyrinthLayout(long seed) {
        this.seed = seed;
        Random random = new Random(mix(seed ^ 0xDAEDA1L));
        int direction = random.nextInt(4);
        sealX = DX[direction] * SIZE * 2 + 2 + random.nextInt(4);
        sealZ = DZ[direction] * SIZE * 2 + 2 + random.nextInt(4);
    }

    static int section(int cell) { return Math.floorDiv(cell, SIZE); }
    static int center(int cell) { return cell * 16 + CENTER; }
    static int opposite(int direction) { return (direction + 2) & 3; }
    static long key(int x, int z) { return ((long) x << 32) | (z & 0xffffffffL); }

    int style(int sx, int sz) { return roll(sx, sz, 1, 4); }
    int lairX(int sx, int sz) {
        return sx == section(sealX) && sz == section(sealZ) ? sealX + 1 : sx * SIZE + 1 + roll(sx, sz, 2, SIZE - 2);
    }

    int lairZ(int sx, int sz) {
        return sx == section(sealX) && sz == section(sealZ) ? sealZ : sz * SIZE + 1 + roll(sx, sz, 3, SIZE - 2);
    }
    boolean lair(int x, int z) {
        int sx = section(x), sz = section(z);
        return Math.max(Math.abs(x), Math.abs(z)) >= 5 && x == lairX(sx, sz) && z == lairZ(sx, sz);
    }

    int rise(int x, int z) {
        return x == 0 && z == 0 || x == sealX && z == sealZ || lair(x, z) ? 0 : roll(x, z, 4, 3);
    }

    int roll(int x, int z, long salt, int bound) {
        return (int) Math.floorMod(hash(x, z, salt), (long) bound);
    }

    private long hash(int x, int z, long salt) {
        return mix(seed ^ mix(key(x, z)) ^ mix(salt));
    }

    private static long mix(long value) {
        value = (value ^ (value >>> 30)) * 0xbf58476d1ce4e5b9L;
        value = (value ^ (value >>> 27)) * 0x94d049bb133111ebL;
        return value ^ (value >>> 31);
    }

    int exits(int x, int z) {
        return sectionMask(section(x), section(z))[(z & (SIZE - 1)) * SIZE + (x & (SIZE - 1))];
    }

    boolean open(int x, int z, int direction) { return (exits(x, z) & (1 << direction)) != 0; }

    // Both chunks use the northern or western cell's coordinates for their shared doorway.
    int offset(int x, int z, int direction) {
        return 6 + roll(x - (direction == 3 ? 1 : 0), z - (direction == 0 ? 1 : 0), 40 + (direction & 1), 4);
    }

    private byte[] sectionMask(int sx, int sz) {
        long key = key(sx, sz);
        byte[] cached = sections.get(key);
        if(cached != null) return cached;

        Random random = new Random(hash(sx, sz, 5));
        byte[] mask = new byte[SIZE * SIZE];
        int[] frontier = new int[mask.length];
        int count = 1;
        frontier[0] = random.nextInt(mask.length);
        int style = style(sx, sz);
        // Vary how often the growing tree continues a long branch instead of growing a new one.
        while(count > 0) {
            int index = random.nextInt(4) > style ? count - 1 : random.nextInt(count);
            int cell = frontier[index], x = cell % SIZE, z = cell / SIZE;
            int first = random.nextInt(4), next = -1;
            for(int turn = 0; turn < 4; turn++) {
                int d = (first + turn) & 3;
                int nx = x + DX[d], nz = z + DZ[d];
                if(nx < 0 || nz < 0 || nx >= SIZE || nz >= SIZE || mask[nz * SIZE + nx] != 0) continue;
                next = nz * SIZE + nx;
                connect(mask, cell, next, d);
                break;
            }
            if(next >= 0) frontier[count++] = next;
            else frontier[index] = frontier[--count];
        }

        for(int z = 0; z < SIZE; z++) for(int x = 0; x < SIZE; x++) {
            int cell = z * SIZE + x;
            int loopChance = 4 + style * 4;
            if(x + 1 < SIZE && random.nextInt(100) < loopChance) connect(mask, cell, cell + 1, 1);
            if(z + 1 < SIZE && random.nextInt(100) < loopChance) connect(mask, cell, cell + SIZE, 2);
        }
        for(int direction = 0; direction < 4; direction++) {
            mask[gate(sx, sz, direction)] |= 1 << direction;
        }
        sections.put(key, mask);
        return mask;
    }

    private static void connect(byte[] mask, int from, int to, int direction) {
        mask[from] |= 1 << direction;
        mask[to] |= 1 << opposite(direction);
    }

    private int gate(int sx, int sz, int direction) {
        int slot = 1 + roll(sx - (direction == 3 ? 1 : 0), sz - (direction == 0 ? 1 : 0),
                50 + (direction & 1), SIZE - 2);
        switch(direction) {
            case 0: return slot;
            case 1: return slot * SIZE + SIZE - 1;
            case 2: return (SIZE - 1) * SIZE + slot;
            default: return slot * SIZE;
        }
    }

    int threadStep(int x, int z, int goalX, int goalZ) {
        int sx = section(x), sz = section(z);
        int dx = section(goalX) - sx, dz = section(goalZ) - sz;
        if(dx != 0 || dz != 0) {
            int direction = Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? 1 : 3) : (dz > 0 ? 2 : 0);
            int gate = gate(sx, sz, direction);
            goalX = sx * SIZE + gate % SIZE;
            goalZ = sz * SIZE + gate / SIZE;
            if(x == goalX && z == goalZ) return direction;
        }
        return firstStep(x, z, goalX, goalZ, sx * SIZE, sz * SIZE, SIZE, (cx, cz) -> true);
    }

    interface CellFilter { boolean allows(int x, int z); }

    int firstStep(int x, int z, int goalX, int goalZ, int minX, int minZ, int size, CellFilter filter) {
        if(goalX < minX || goalX >= minX + size || goalZ < minZ || goalZ >= minZ + size
                || x == goalX && z == goalZ) return NO_STEP;
        int[] queue = new int[size * size];
        byte[] first = new byte[queue.length];
        int start = (z - minZ) * size + x - minX, end = (goalZ - minZ) * size + goalX - minX;
        first[start] = -1;
        queue[0] = start;
        for(int read = 0, count = 1; read < count; read++) {
            int cell = queue[read], lx = cell % size, lz = cell / size;
            int exits = exits(minX + lx, minZ + lz);
            for(int d = 0; d < 4; d++) {
                if((exits & (1 << d)) == 0) continue;
                int nx = lx + DX[d], nz = lz + DZ[d];
                if(nx < 0 || nz < 0 || nx >= size || nz >= size) continue;
                int next = nz * size + nx;
                if(first[next] != 0 || !filter.allows(minX + nx, minZ + nz)) continue;
                first[next] = cell == start ? (byte) (d + 1) : first[cell];
                if(next == end) return first[next] - 1;
                queue[count++] = next;
            }
        }
        return NO_STEP;
    }
}
