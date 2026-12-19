package com.hbm.world.season;

public enum Season {
    SPRING("spring", 1.25F, 0.06F, 0x80BB4F, 0x72B947, 0.22F),
    SUMMER("summer", 1.5F, 0.32F, 0x659336, 0x529242, 0.20F),
    AUTUMN("autumn", 0.75F, -0.16F, 0xAC994F, 0xBD7134, 0.62F),
    WINTER("winter", 0.25F, -0.80F, 0x9A9D81, 0x899087, 0.67F);

    private static final Season[] CYCLE = values();

    public final String key;
    final float growth;
    final float temperature;
    final int grass;
    final int foliage;
    final float tint;

    Season(String key, float growth, float temperature, int grass, int foliage, float tint) {
        this.key = key;
        this.growth = growth;
        this.temperature = temperature;
        this.grass = grass;
        this.foliage = foliage;
        this.tint = tint;
    }

    Season next() {
        return CYCLE[(ordinal() + 1) % CYCLE.length];
    }

    public static Season byId(int id) {
        return id >= 0 && id < CYCLE.length ? CYCLE[id] : null;
    }
}
