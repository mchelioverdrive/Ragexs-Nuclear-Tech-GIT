package com.hbm.handler.restraint;

import com.hbm.handler.restraint.ExecutionDeviceEffects.Cue;

/** Cut depths measured from the feet of the 34-pixel villager model at the hopper lip. */
public enum WoodchipperStage {
    // The robe covers the last six pixels of the legs. Folded arms overlap the upper torso.
    LEGS(6F, Cue.CHIPPER_LEGS),
    TORSO(18F, Cue.CHIPPER_TORSO),
    ARMS(22.5F, Cue.CHIPPER_ARMS),
    HEAD(34F, Cue.CHIPPER_HEAD);

    public static final float HEIGHT = 34F;
    public static final float BABY_SCALE = 0.5F;
    public static final float VILLAGER_SCALE = 0.9375F;
    public static final int ADULT_PERIOD = 20, BABY_PERIOD = 16;
    private static final WoodchipperStage[] STAGES = values();
    public final float depth;
    public final Cue cue;

    WoodchipperStage(float pixels, Cue cue) {
        depth = pixels / HEIGHT;
        this.cue = cue;
    }

    public boolean reached(float intake) {
        return intake >= depth;
    }

    public static WoodchipperStage next(float intake) {
        for(WoodchipperStage stage : STAGES) if(!stage.reached(intake)) return stage;
        return null;
    }
}
