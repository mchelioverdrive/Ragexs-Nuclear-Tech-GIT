package com.hbm.config;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.minecraftforge.common.config.Configuration;

public final class CloverConfig {
    private CloverConfig() { }

    public static boolean natural = true, terrain = true, parasites = true, cameraShake = true;
    public static boolean parasiteIllnessEnabled = true, parasiteMilkTreatment = false;
    public static int emergenceChance = 1200, incapacitationTicks = 1200, blocksPerTick = 160;
    public static int maxParasites = 24, parasiteIllnessSeconds = 180, renderDistance = 384;
    public static float scale = 1F, health = 1024F, damage = 48F, resistance = 0.90F;
    public static float incapacitationThreshold = 400F, recoveryRate = 0.35F, nuclearThreshold = 10000F;
    public static float soundVolume = 1F, animationDetail = 1F;
    public static Set<Integer> dimensions = new HashSet<Integer>(Arrays.asList(0));
    public static Set<String> protectedBlocks = new HashSet<String>();

    public static void loadFromConfig(Configuration c) {
        String s = CommonConfig.CATEGORY_MOBS + ".cloverfield";
        natural = flag(c,s,"naturalSpawning",true,"Permit rare ocean emergence events.");
        emergenceChance = integer(c,s,"emergenceChance",1200,1,1000000,"One in N chance per loaded dimension each minute (subject to ocean availability).");
        dimensions.clear();
        for(int id : c.get(s,"dimensions",new int[]{0},"Natural emergence dimension IDs.").getIntList()) dimensions.add(id);
        scale = number(c,s,"scale",1F,0.15F,1.5F,"One is approximately 76 blocks tall.");
        health = number(c,s,"health",1024F,20F,1024F,"Maximum displayed health; subject to the native 1.7.10 attribute limit.");
        damage = number(c,s,"attackDamage",48F,1F,500F,"Base physical attack damage.");
        resistance = number(c,s,"conventionalResistance",0.90F,0F,0.999F,"Fraction of conventional damage resisted.");
        incapacitationThreshold = number(c,s,"incapacitationThreshold",400F,1F,100000F,"Accumulated temporary injury that causes collapse.");
        incapacitationTicks = integer(c,s,"incapacitationTicks",1200,100,72000,"Ticks before recovery can begin.");
        recoveryRate = number(c,s,"recoveryPerTick",0.35F,0.01F,100F,"Temporary injury healed per quiet tick.");
        nuclearThreshold = number(c,s,"nuclearDestructionThreshold",10000F,1F,100000000F,"Fictional detonation exposure score required in a single nuclear hit.");
        terrain = flag(c,s,"terrainDestruction",true,"Allow component contact damage to terrain when mobGriefing is enabled.");
        blocksPerTick = integer(c,s,"blocksPerTick",160,0,2048,"Dimension-wide maximum contact block checks each tick.");
        protectedBlocks = new HashSet<String>(Arrays.asList(c.get(s,"protectedBlocks",new String[]{"minecraft:obsidian"},"Additional protected block registry names.").getStringList()));
        parasites = flag(c,s,"parasiteSpawning",true,"Allow Clover to shed parasites.");
        maxParasites = integer(c,s,"maximumParasites",24,0,128,"Maximum associated living parasites, including unloaded ones.");
        parasiteIllnessEnabled = flag(c,s,"parasiteIllness",true,"Enable progressive fictional parasite bite illness.");
        parasiteIllnessSeconds = integer(c,s,"parasiteIllnessSeconds",180,20,86400,"Total illness progression time.");
        parasiteMilkTreatment = flag(c,s,"parasiteMilkTreatment",false,"Allow milk to clear the illness.");
        soundVolume = number(c,s,"soundVolume",1F,0F,4F,"Creature sound volume multiplier.");
        cameraShake = flag(c,s,"cameraShake",true,"Send local physical impact shake cues.");
        renderDistance = integer(c,s,"renderDistance",384,96,768,"Maximum client creature render distance, limited by server tracking and chunk view.");
        animationDetail = number(c,s,"animationDetail",1F,0.25F,1F,"Detail of secondary client animation and geometry.");
    }

    private static boolean flag(Configuration c,String s,String k,boolean v,String description) {
        return c.get(s,k,v,description).getBoolean(v);
    }
    private static int integer(Configuration c,String s,String k,int v,int min,int max,String description) {
        return c.get(s,k,v,description,min,max).getInt();
    }
    private static float number(Configuration c,String s,String k,float v,float min,float max,String description) {
        return (float)c.get(s,k,(double)v,description,min,max).getDouble();
    }
}
