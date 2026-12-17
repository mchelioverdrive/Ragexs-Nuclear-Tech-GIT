package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import com.hbm.packet.PacketDispatcher;
import com.hbm.packet.toclient.UnderworldTitlePacket;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.util.FakePlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The server confirms location transitions. The client uses the same landmarks to drop stale queued titles. */
final class UnderworldTitles {
    private static final String AMBIENCE = "hbm:underworld.ambience.";
    private static final int ICE = 0xC2E9FF;
    private static final int EMBER = 0xEB945C;
    private static final int ASH = 0xC4B6A1;

    enum Title {
        LIMBO("limbo", 0xC8C0A5, 0xD1B785, AMBIENCE + "limbo"),
        LUST("lust", 0xC4BAE6, ASH, AMBIENCE + "lust"),
        GLUTTONY("gluttony", 0xA8BDC6, ASH, AMBIENCE + "gluttony"),
        GREED("greed", 0xE0B972, ASH, AMBIENCE + "greed"),
        WRATH("wrath", 0xBFACD0, ASH, AMBIENCE + "wrath"),
        HERESY("heresy", 0xD65F44, EMBER, AMBIENCE + "heresy"),
        VIOLENCE("violence", 0xD96A52, EMBER, AMBIENCE + "violence_outer"),
        FRAUD("fraud", 0xDB9D6E, ASH, AMBIENCE + "bolgia_1"),
        TREASON("treason", ICE, 0xF1F8FF, AMBIENCE + "caina"),
        GATES("gates", ASH),
        ACHERON("acheron", 0xBCC7CC),
        STYX("styx", 0xACA9C2),
        DIS("dis", EMBER),
        PHLEGETHON("phlegethon", 0xD96A52),
        FOREST("forest", 0xB3C6A8),
        DESERT("desert", EMBER),
        MALEBOLGE("malebolge", 0xDB9D6E),
        BOLGIA_1("bolgia_1", ASH),
        BOLGIA_2("bolgia_2", ASH),
        BOLGIA_3("bolgia_3", ASH),
        BOLGIA_4("bolgia_4", ASH),
        BOLGIA_5("bolgia_5", ASH),
        BOLGIA_6("bolgia_6", ASH),
        BOLGIA_7("bolgia_7", ASH),
        BOLGIA_8("bolgia_8", ASH),
        BOLGIA_9("bolgia_9", ASH),
        BOLGIA_10("bolgia_10", ASH),
        GIANTS_WELL("giants_well", ASH),
        COCYTUS("cocytus", ICE),
        CAINA("caina", ICE),
        ANTENORA("antenora", ICE),
        PTOLOMEA("ptolomea", ICE),
        JUDECCA("judecca", ICE, 0xF1F8FF, "hbm:underworld.creature.lucifer.idle"),
        LUCIFER("lucifer", ICE);

        final String key, sound;
        final int color, subtitleColor;

        Title(String key, int color) {
            this(key, color, 0xF1EBE3, null);
        }

        Title(String key, int color, int subtitleColor, String sound) {
            this.key = "underworld.title." + key;
            this.color = color;
            this.subtitleColor = subtitleColor;
            this.sound = sound;
        }

        boolean circle() { return ordinal() <= TREASON.ordinal(); }

        boolean trench() { return ordinal() >= BOLGIA_1.ordinal() && ordinal() <= BOLGIA_10.ordinal(); }

        long bit() { return 1L << ordinal(); }
    }

    static final Title[] ORDER = Title.values();
    private static final Map<UUID, Transition> PLAYERS = new HashMap<>();

    private UnderworldTitles() { }

    static void tick(EntityPlayerMP player) {
        if(player instanceof FakePlayer) return;
        if(!UnderworldEvents.inside(player.worldObj)) {
            logout(player);
            return;
        }
        if(!player.isEntityAlive()) return;
        Transition transition = PLAYERS.computeIfAbsent(player.getUniqueID(), id -> new Transition());
        int x = MathHelper.floor_double(player.posX), z = MathHelper.floor_double(player.posZ);
        UnderworldRegion region = UnderworldRegion.at(x, z);
        transition.observedRegion = region;
        long current = at(region, x, z);
        if(current != transition.candidate) {
            transition.candidate = current;
            transition.held = 0;
        }
        if(current == transition.confirmed || transition.held++ < UnderworldConfig.titleDebounceTicks) return;
        long entered = current & ~transition.confirmed;
        transition.confirmed = current;
        if(entered != 0) PacketDispatcher.wrapper.sendTo(new UnderworldTitlePacket(player.dimension, entered), player);
    }

    static void checkpointLanding(EntityPlayerMP player) {
        Transition transition = PLAYERS.get(player.getUniqueID());
        if(transition == null) return;
        int x = MathHelper.floor_double(player.posX), z = MathHelper.floor_double(player.posZ);
        UnderworldRegion region = UnderworldRegion.at(x, z);
        if(region != transition.observedRegion) return;
        // A checkpoint can shift the player to another landmark within the same region.
        transition.confirmed = transition.candidate = at(region, x, z);
        transition.held = 0;
    }

    static void logout(EntityPlayerMP player) {
        PLAYERS.remove(player.getUniqueID());
    }

    static long at(EntityPlayer player) {
        int x = MathHelper.floor_double(player.posX), z = MathHelper.floor_double(player.posZ);
        return at(UnderworldRegion.at(x, z), x, z);
    }

    private static long at(UnderworldRegion region, int x, int z) {
        long circle = region.circle > 0 ? ORDER[region.circle - 1].bit() : 0;
        switch(region) {
            case LEGACY:
                if(x >= UnderworldRegion.NEW_CAVERN) return 0;
                switch(UnderworldTerrain.Region.at(x, z)) {
                    case SHORE: case ACHERON: return Title.ACHERON.bit();
                    case GATES: return Title.GATES.bit();
                    case STYX: return Title.STYX.bit();
                    default: return 0;
                }
            case WRATH:
                return x >= UnderworldRegion.STYX_WEST_EDGE && x < UnderworldRegion.STYX_EAST_EDGE
                        ? circle | Title.STYX.bit() : circle;
            case DIS: return circle | Title.DIS.bit();
            case VIOLENCE_OUTER: return circle | Title.PHLEGETHON.bit();
            case VIOLENCE_MIDDLE: return circle | Title.FOREST.bit();
            case VIOLENCE_INNER: return circle | Title.DESERT.bit();
            case CAINA: return circle | Title.COCYTUS.bit() | Title.CAINA.bit();
            case ANTENORA: return circle | Title.COCYTUS.bit() | Title.ANTENORA.bit();
            case PTOLOMEA: return circle | Title.COCYTUS.bit() | Title.PTOLOMEA.bit();
            case JUDECCA:
                long lake = circle | Title.COCYTUS.bit() | Title.JUDECCA.bit();
                return UnderworldRegion.containsStructure("lucifer", x, z) ? lake | Title.LUCIFER.bit() : lake;
            default:
                if(region.circle != 8) return circle;
                Title trench = ORDER[Title.BOLGIA_1.ordinal() + region.ordinal() - UnderworldRegion.BOLGIA_1.ordinal()];
                long fraud = circle | Title.MALEBOLGE.bit() | trench.bit();
                return region == UnderworldRegion.BOLGIA_10 && UnderworldRegion.containsStructure("giants_well", x, z)
                        ? fraud | Title.GIANTS_WELL.bit() : fraud;
        }
    }

    private static final class Transition {
        UnderworldRegion observedRegion;
        long candidate, confirmed;
        int held;
    }
}
