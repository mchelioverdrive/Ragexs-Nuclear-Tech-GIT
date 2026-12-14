package com.hbm.blocks.machine;

import com.hbm.blocks.machine.BlockRestraintDevice.Kind;

import java.util.EnumMap;
import java.util.Map;

/** Model pixels in the common restraint-device coordinate system. */
public final class ExecutionDeviceGeometry {
    public enum Surface {
        WOOD(0, 0), IRON(128, 0), STONE(0, 128), STRAP(128, 128);

        public final int u, v;

        Surface(int u, int v) { this.u = u; this.v = v; }
    }

    public static final class Part {
        public final Surface surface;
        public final int x, y, z, width, height, depth;
        public final boolean solid;

        private Part(Surface surface, int x, int y, int z, int width, int height, int depth, boolean solid) {
            this.surface = surface;
            this.x = x; this.y = y; this.z = z;
            this.width = width; this.height = height; this.depth = depth;
            this.solid = solid;
        }
    }

    private static final Map<Kind, Part[]> FRAMES = new EnumMap<>(Kind.class);

    static {
        FRAMES.put(Kind.IRON_MAIDEN, new Part[] {
                iron(-12, 0, -11, 24, 3, 22), iron(-12, 3, -11, 2, 39, 21), iron(10, 3, -11, 2, 39, 21),
                iron(-10, 3, -11, 20, 39, 2), iron(-12, 42, -11, 24, 3, 22), iron(-8, 45, -7, 16, 3, 14),
                iron(-13, 6, -10, 1, 2, 20), iron(12, 6, -10, 1, 2, 20),
                iron(-13, 36, -10, 1, 2, 20), iron(12, 36, -10, 1, 2, 20)
        });
        FRAMES.put(Kind.STONE_PRESS, platform());
        FRAMES.put(Kind.BOILING_CAULDRON, new Part[] {
                iron(-13, 4, -13, 26, 3, 26), iron(-14, 7, -14, 3, 18, 28), iron(11, 7, -14, 3, 18, 28),
                iron(-11, 7, -14, 22, 18, 3), iron(-11, 7, 11, 22, 18, 3),
                iron(-15, 24, -15, 3, 3, 30), iron(12, 24, -15, 3, 3, 30),
                iron(-12, 24, -15, 24, 3, 3), iron(-12, 24, 12, 24, 3, 3),
                iron(-12, 0, -12, 4, 4, 4), iron(8, 0, -12, 4, 4, 4), iron(-12, 0, 8, 4, 4, 4), iron(8, 0, 8, 4, 4, 4)
        });
        FRAMES.put(Kind.ROMAN_CANDLE, new Part[] {
                wood(-8, 0, -7, 16, 4, 14), wood(-3, 4, -7, 6, 38, 4),
                wood(-7, 4, -6, 4, 3, 11), wood(3, 4, -6, 4, 3, 11), strap(-4, 18, -8, 8, 3, 6)
        });
        FRAMES.put(Kind.CRUCIFIXION, new Part[] {
                wood(-8, 0, -8, 16, 3, 14), wood(-3, 3, -7, 6, 43, 4), wood(-17, 28, -7, 34, 5, 4),
                strap(-16, 28, -8, 3, 5, 6), strap(13, 28, -8, 3, 5, 6), wood(-4, 6, -3, 8, 2, 6)
        });
        FRAMES.put(Kind.IMMUREMENT, new Part[] {
                stone(-8, 0, -8, 16, 3, 16), iron(-5, 3, -7, 10, 4, 3), strap(-4, 4, -4, 8, 2, 4)
        });
        FRAMES.put(Kind.HEAD_CRUSHER, new Part[] {
                iron(-8, 0, -8, 16, 3, 16), iron(-12, 3, -6, 3, 35, 7), iron(9, 3, -6, 3, 35, 7),
                iron(-12, 38, -6, 24, 3, 9), iron(-8, 23, -6, 16, 2, 3), strap(-5, 3, -4, 10, 2, 12)
        });
        FRAMES.put(Kind.WAIST_CHOP, cuttingFrame());
        FRAMES.put(Kind.SAWING, cuttingFrame());
        FRAMES.put(Kind.IMPALEMENT, new Part[] {
                wood(-8, 0, -8, 16, 4, 16), wood(-3, 4, -7, 6, 31, 5),
                wood(-2, 35, -7, 4, 5, 4), iron(-1, 40, -7, 2, 5, 3), strap(-4, 17, -8, 8, 4, 7)
        });
        FRAMES.put(Kind.BREAKING_WHEEL, new Part[] {
                wood(-13, 0, -8, 26, 3, 18), wood(-12, 3, -9, 4, 16, 5), wood(8, 3, -9, 4, 16, 5)
        });
        FRAMES.put(Kind.ISHIKOZUME, new Part[] {
                stone(-8, -1, -8, 3, 2, 16), stone(5, -1, -8, 3, 2, 16),
                stone(-5, -1, -8, 10, 2, 3), stone(-5, -1, 5, 10, 2, 3), iron(-3, 1, 5, 6, 2, 3)
        });
        FRAMES.put(Kind.POENA_CULLEI, new Part[] { wood(-8, 0, -8, 16, 2, 16) });
    }

    private ExecutionDeviceGeometry() { }

    public static Part[] frame(Kind kind) { return FRAMES.get(kind); }

    public static int[] dimensions(Kind kind) {
        switch(kind) {
            case IMMUREMENT: case POENA_CULLEI: return new int[] {0, 0, 0, 0, 0, 0};
            case ISHIKOZUME: return new int[] {0, 2, 0, 0, 0, 0};
            case ROMAN_CANDLE: case IMPALEMENT: return new int[] {2, 0, 0, 0, 0, 0};
            case STONE_PRESS: return new int[] {1, 0, 1, 1, 1, 1};
            case BOILING_CAULDRON: return new int[] {1, 0, 1, 1, 1, 1};
            default: return new int[] {2, 0, 1, 1, 1, 1};
        }
    }

    private static Part[] platform() {
        return new Part[] {
                wood(-10, 8, -19, 20, 3, 38), wood(-9, 0, -18, 4, 8, 4), wood(5, 0, -18, 4, 8, 4),
                wood(-9, 0, 14, 4, 8, 4), wood(5, 0, 14, 4, 8, 4),
                strap(-10, 11, -7, 20, 1, 3), strap(-10, 11, 11, 20, 1, 3)
        };
    }

    private static Part[] cuttingFrame() {
        return new Part[] {
                wood(-10, 8, -19, 20, 3, 38), wood(-9, 0, -17, 18, 8, 4), wood(-9, 0, 13, 18, 8, 4),
                wood(-13, 0, -3, 3, 39, 5), wood(10, 0, -3, 3, 39, 5), wood(-13, 38, -3, 26, 4, 5),
                iron(-10, 13, -2, 1, 23, 3), iron(9, 13, -2, 1, 23, 3), strap(-10, 11, 11, 20, 1, 3)
        };
    }

    private static Part wood(int x, int y, int z, int w, int h, int d) { return new Part(Surface.WOOD, x, y, z, w, h, d, true); }
    private static Part iron(int x, int y, int z, int w, int h, int d) { return new Part(Surface.IRON, x, y, z, w, h, d, true); }
    private static Part stone(int x, int y, int z, int w, int h, int d) { return new Part(Surface.STONE, x, y, z, w, h, d, true); }
    private static Part strap(int x, int y, int z, int w, int h, int d) { return new Part(Surface.STRAP, x, y, z, w, h, d, false); }
}
