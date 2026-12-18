package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import com.hbm.entity.mob.mythology.EntityMinotaur;
import com.hbm.lib.RefStrings;
import com.hbm.main.MainRegistry;
import com.hbm.world.underworld.UnderworldCreature.Kind;
import com.hbm.world.underworld.UnderworldCreature.SoulStyle;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.registry.EntityRegistry;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.ForgeEventFactory;

import java.lang.ref.WeakReference;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class UnderworldPopulation {
    private static final Map<Kind, Species> SPECIES = new EnumMap<>(Kind.class);
    private static final Map<String, Kind> BY_NAME = new LinkedHashMap<>();
    private static final Map<String, SoulStyle> PUNISHMENTS = new LinkedHashMap<>();
    private static final Map<UnderworldRegion, Habitat> HABITATS = new EnumMap<>(UnderworldRegion.class);
    private static final Map<WorldServer, EnumMap<Kind, WeakReference<UnderworldCreature>>> ACTIVE_LANDMARKS = new WeakHashMap<>();

    private static final class Species {
        final Class<? extends UnderworldCreature> type;
        final Function<World, UnderworldCreature> factory;

        Species(Class<? extends UnderworldCreature> type, Function<World, UnderworldCreature> factory) {
            this.type = type;
            this.factory = factory;
        }
    }

    private static final class Landmark {
        final Kind kind;
        final String structure;
        final int dx, dz;

        Landmark(Kind kind, String structure, int dx, int dz) {
            this.kind = kind;
            this.structure = structure;
            this.dx = dx;
            this.dz = dz;
        }

        ChunkCoordinates position() {
            ChunkCoordinates location = UnderworldRegion.locate(structure);
            if (location == null) return null;
            int x = location.posX + dx;
            int y = UnderworldRegion.floorOfRoad(x) + 1;
            return new ChunkCoordinates(x, y, location.posZ + dz);
        }
    }

    private static final class Habitat {
        final SoulStyle punishment, secondaryPunishment;
        final Kind creature;

        Habitat(SoulStyle punishment, SoulStyle secondaryPunishment, Kind creature) {
            this.punishment = punishment;
            this.secondaryPunishment = secondaryPunishment;
            this.creature = creature;
        }
    }

    private static final Landmark[] LANDMARKS = {
            new Landmark(Kind.MINOS, "judgment", 0, -3),
            new Landmark(Kind.CERBERUS, "cerberus", 0, 0),
            new Landmark(Kind.PLUTUS, "plutus", 0, 2),
            new Landmark(Kind.ALECTO, "dis_gate", 0, -7),
            new Landmark(Kind.MEGAERA, "dis_gate", -8, 0),
            new Landmark(Kind.TISIPHONE, "dis_gate", 0, 7),
            new Landmark(Kind.MEDUSA, "dis_gate", -3, 1),
            new Landmark(Kind.HEAVENLY_ANGEL, "dis_gate", -13, 4),
            new Landmark(Kind.CHIRON, "phlegethon", -14, 4),
            new Landmark(Kind.NESSUS, "nessus", 0, 0),
            new Landmark(Kind.PHOLUS, "phlegethon_far", 10, -2),
            new Landmark(Kind.CAPANEUS, "capaneus", 0, 0),
            new Landmark(Kind.GERYON, "geryon", 0, 0),
            new Landmark(Kind.MALACODA, "barrators", 56, 0),
            new Landmark(Kind.NIMROD, "giants_well", -15, -3),
            new Landmark(Kind.EPHIALTES, "giants_well", -6, 8),
            new Landmark(Kind.ANTAEUS, "antaeus", 3, 0),
            new Landmark(Kind.LUCIFER, "lucifer", 0, 0),
            new Landmark(Kind.JUDAS, "lucifer", 1, -6),
            new Landmark(Kind.BRUTUS, "lucifer", -6, -4),
            new Landmark(Kind.CASSIUS, "lucifer", 7, -3)
    };

    static {
        species(Kind.MINOS, UnderworldCreature.Minos.class, UnderworldCreature.Minos::new);
        species(Kind.CERBERUS, UnderworldCreature.Cerberus.class, UnderworldCreature.Cerberus::new);
        species(Kind.PLUTUS, UnderworldCreature.Plutus.class, UnderworldCreature.Plutus::new);
        species(Kind.FALLEN_ANGEL, UnderworldCreature.FallenAngel.class, UnderworldCreature.FallenAngel::new);
        species(Kind.ALECTO, UnderworldCreature.Alecto.class, UnderworldCreature.Alecto::new);
        species(Kind.MEGAERA, UnderworldCreature.Megaera.class, UnderworldCreature.Megaera::new);
        species(Kind.TISIPHONE, UnderworldCreature.Tisiphone.class, UnderworldCreature.Tisiphone::new);
        species(Kind.MEDUSA, UnderworldCreature.Medusa.class, UnderworldCreature.Medusa::new);
        species(Kind.HEAVENLY_ANGEL, UnderworldCreature.HeavenlyAngel.class, UnderworldCreature.HeavenlyAngel::new);
        species(Kind.CENTAUR, UnderworldCreature.Centaur.class, UnderworldCreature.Centaur::new);
        species(Kind.CHIRON, UnderworldCreature.Chiron.class, UnderworldCreature.Chiron::new);
        species(Kind.NESSUS, UnderworldCreature.Nessus.class, UnderworldCreature.Nessus::new);
        species(Kind.PHOLUS, UnderworldCreature.Pholus.class, UnderworldCreature.Pholus::new);
        species(Kind.HARPY, UnderworldCreature.Harpy.class, UnderworldCreature.Harpy::new);
        species(Kind.LIVING_TREE, UnderworldCreature.LivingTree.class, UnderworldCreature.LivingTree::new);
        species(Kind.CAPANEUS, UnderworldCreature.Capaneus.class, UnderworldCreature.Capaneus::new);
        species(Kind.GERYON, UnderworldCreature.Geryon.class, UnderworldCreature.Geryon::new);
        species(Kind.INFERNAL_DEMON, UnderworldCreature.InfernalDemon.class, UnderworldCreature.InfernalDemon::new);
        species(Kind.MALEBRANCHE, UnderworldCreature.Malebranche.class, UnderworldCreature.Malebranche::new);
        species(Kind.MALACODA, UnderworldCreature.Malacoda.class, UnderworldCreature.Malacoda::new);
        species(Kind.INFERNAL_SERPENT, UnderworldCreature.InfernalSerpent.class, UnderworldCreature.InfernalSerpent::new);
        species(Kind.GIANT, UnderworldCreature.Giant.class, UnderworldCreature.Giant::new);
        species(Kind.NIMROD, UnderworldCreature.Nimrod.class, UnderworldCreature.Nimrod::new);
        species(Kind.EPHIALTES, UnderworldCreature.Ephialtes.class, UnderworldCreature.Ephialtes::new);
        species(Kind.ANTAEUS, UnderworldCreature.Antaeus.class, UnderworldCreature.Antaeus::new);
        species(Kind.LUCIFER, UnderworldCreature.Lucifer.class, UnderworldCreature.Lucifer::new);
        species(Kind.CONDEMNED_SOUL, UnderworldCreature.Soul.class, UnderworldCreature.Soul::new);
        species(Kind.JUDAS, UnderworldCreature.Judas.class, UnderworldCreature.Judas::new);
        species(Kind.BRUTUS, UnderworldCreature.Brutus.class, UnderworldCreature.Brutus::new);
        species(Kind.CASSIUS, UnderworldCreature.Cassius.class, UnderworldCreature.Cassius::new);
        species(Kind.STONE_WEIGHT, UnderworldCreature.StoneWeight.class, UnderworldCreature.StoneWeight::new);
        for (SoulStyle style : SoulStyle.values()) {
            String id = "soul_" + style.name().toLowerCase(Locale.ROOT);
            BY_NAME.put(id, Kind.CONDEMNED_SOUL);
            PUNISHMENTS.put(id, style);
        }

        habitat(UnderworldRegion.LIMBO, SoulStyle.WANDERING, null, null);
        habitat(UnderworldRegion.LUST, SoulStyle.HURRICANE, null, null);
        habitat(UnderworldRegion.GLUTTONY, SoulStyle.GLUTTON, null, null);
        habitat(UnderworldRegion.GREED, SoulStyle.PUSHER, null, Kind.STONE_WEIGHT);
        habitat(UnderworldRegion.WRATH, SoulStyle.WRATHFUL, SoulStyle.SUBMERGED, null);
        habitat(UnderworldRegion.DIS, null, null, Kind.FALLEN_ANGEL);
        habitat(UnderworldRegion.HERESY, SoulStyle.ENTOMBED, null, Kind.FALLEN_ANGEL);
        habitat(UnderworldRegion.VIOLENCE_OUTER, SoulStyle.BLOODBOUND, null, Kind.CENTAUR);
        habitat(UnderworldRegion.VIOLENCE_MIDDLE, null, null, Kind.HARPY);
        habitat(UnderworldRegion.VIOLENCE_INNER, SoulStyle.SCORCHED, null, null);
        habitat(UnderworldRegion.BOLGIA_1, SoulStyle.HERDED, null, Kind.INFERNAL_DEMON);
        habitat(UnderworldRegion.BOLGIA_2, SoulStyle.SEWAGE, null, null);
        habitat(UnderworldRegion.BOLGIA_3, SoulStyle.INVERTED, null, null);
        habitat(UnderworldRegion.BOLGIA_4, SoulStyle.BACKWARD, null, null);
        habitat(UnderworldRegion.BOLGIA_5, SoulStyle.PITCH, null, Kind.MALEBRANCHE);
        habitat(UnderworldRegion.BOLGIA_6, SoulStyle.GILDED, null, null);
        habitat(UnderworldRegion.BOLGIA_7, SoulStyle.SHED, null, Kind.INFERNAL_SERPENT);
        habitat(UnderworldRegion.BOLGIA_8, SoulStyle.FLAME, null, null);
        habitat(UnderworldRegion.BOLGIA_9, SoulStyle.DISCORD, null, Kind.INFERNAL_DEMON);
        habitat(UnderworldRegion.BOLGIA_10, SoulStyle.INFECTED, null, Kind.GIANT);
        habitat(UnderworldRegion.CAINA, SoulStyle.CAINA, null, null);
        habitat(UnderworldRegion.ANTENORA, SoulStyle.ANTENORA, null, null);
        habitat(UnderworldRegion.PTOLOMEA, SoulStyle.PTOLOMEA, null, null);
        habitat(UnderworldRegion.JUDECCA, SoulStyle.JUDECCA, null, null);
    }

    private UnderworldPopulation() { }

    private static void species(Kind kind, Class<? extends UnderworldCreature> type, Function<World, UnderworldCreature> factory) {
        SPECIES.put(kind, new Species(type, factory));
        BY_NAME.put(kind.id, kind);
    }

    private static void habitat(UnderworldRegion region, SoulStyle punishment, SoulStyle secondary, Kind kind) {
        HABITATS.put(region, new Habitat(punishment, secondary, kind));
    }

    public static Collection<String> names() { return Collections.unmodifiableSet(BY_NAME.keySet()); }

    public static Collection<Class<? extends UnderworldCreature>> registeredTypes() {
        return SPECIES.values().stream().map(species -> species.type).collect(Collectors.toList());
    }

    static int registerEntities(int firstId) {
        for (Map.Entry<Kind, Species> entry : SPECIES.entrySet()) {
            Kind kind = entry.getKey();
            Class<? extends UnderworldCreature> type = entry.getValue().type;
            String id = "inferno_" + kind.id;
            if (!kind.isUnique() && kind != Kind.STONE_WEIGHT) {
                EntityRegistry.registerGlobalEntityID(type, RefStrings.MODID + "." + id,
                        EntityRegistry.findGlobalUniqueEntityId(), kind.color, kind.accent);
            }
            int range = kind == Kind.LUCIFER ? 240 : kind.height >= 5 ? 144 : 80;
            EntityRegistry.registerModEntity(type, id, firstId++, MainRegistry.instance, range, 2, true);
        }
        return firstId;
    }

    public static UnderworldCreature spawn(WorldServer world, String id, int x, int y, int z) {
        String name = id.toLowerCase(Locale.ROOT);
        Kind kind = BY_NAME.get(name);
        if (kind == null) return null;
        UnderworldCreature creature = SPECIES.get(kind).factory.apply(world);
        SoulStyle style = PUNISHMENTS.get(name);
        if (style == null && kind == Kind.CONDEMNED_SOUL) style = punishment(UnderworldRegion.at(x, z));
        if (style != null) creature.setSoul(style, world.rand.nextInt(2));
        if (!findSpace(world, creature, x, z, y, 3, false)) return null;
        creature.setHome(false);
        return world.spawnEntityInWorld(creature) ? creature : null;
    }

    public static String debugGuardians(EntityPlayerMP player) {
        AxisAlignedBB bounds = player.boundingBox.expand(32, 20, 32);
        List<UnderworldCreature> nearby = player.worldObj.getEntitiesWithinAABB(UnderworldCreature.class,
                bounds);
        String result = nearby.stream()
                .filter(entry -> entry.isEntityAlive() && (entry.kind().isUnique() ||
                        entry.kind() == Kind.FALLEN_ANGEL || entry.kind() == Kind.MALEBRANCHE))
                .map(UnderworldCreature::getCommandSenderName).distinct().sorted().collect(Collectors.joining(", "));
        for(Object entry : player.worldObj.getEntitiesWithinAABB(EntityMinotaur.class, bounds)) {
            EntityMinotaur minotaur = (EntityMinotaur) entry;
            if(minotaur.isEntityAlive() && minotaur.isUnderworldGuardian())
                return result.isEmpty() ? minotaur.getCommandSenderName() : result + ", " + minotaur.getCommandSenderName();
        }
        return result.isEmpty() ? "none" : result;
    }

    static SoulStyle punishment(UnderworldRegion region) {
        Habitat habitat = HABITATS.get(region);
        return habitat == null || habitat.punishment == null ? SoulStyle.WANDERING : habitat.punishment;
    }

    public static void tick(WorldServer world) {
        if (!UnderworldConfig.enabled || world.getTotalWorldTime() % 20 != 7) return;
        boolean ambient = world.getGameRules().getGameRuleBooleanValue("doMobSpawning") &&
                UnderworldConfig.populationLimit > 0 && UnderworldConfig.spawnRate > 0;
        for (Object entry : world.playerEntities) {
            if (!(entry instanceof EntityPlayerMP) || entry instanceof FakePlayer) continue;
            EntityPlayerMP player = (EntityPlayerMP) entry;
            if (!player.isEntityAlive()) continue;
            int x = MathHelper.floor_double(player.posX), y = MathHelper.floor_double(player.posY);
            int z = MathHelper.floor_double(player.posZ);
            UnderworldRegion region = UnderworldRegion.at(x, z);
            Habitat habitat = HABITATS.get(region);
            if (ambient && habitat != null && world.rand.nextInt(100) < UnderworldConfig.spawnRate) {
                int count = world.getEntitiesWithinAABB(UnderworldCreature.class, player.boundingBox.expand(38, 18, 38)).size();
                int available = UnderworldConfig.populationLimit - count;
                if (available > 0) spawnAmbient(world, region, habitat, x, y, z, available);
            }
            if (region != UnderworldRegion.LEGACY) spawnLandmarks(world, player);
        }
    }

    private static void spawnLandmarks(WorldServer world, EntityPlayerMP player) {
        EnumMap<Kind, WeakReference<UnderworldCreature>> active = ACTIVE_LANDMARKS.computeIfAbsent(world, w -> new EnumMap<>(Kind.class));
        for (Landmark landmark : LANDMARKS) {
            ChunkCoordinates position = landmark.position();
            if (position == null || player.getDistanceSq(position.posX + .5, position.posY, position.posZ + .5) > 37 * 37) continue;
            WeakReference<UnderworldCreature> reference = active.get(landmark.kind);
            UnderworldCreature existing = reference == null ? null : reference.get();
            if (existing != null && !existing.isDead && world.getEntityByID(existing.getEntityId()) == existing) continue;
            int x = position.posX, y = position.posY, z = position.posZ;
            if (!world.checkChunksExist(x - 18, 0, z - 18, x + 18, 255, z + 18)) continue;
            AxisAlignedBB search = AxisAlignedBB.getBoundingBox(x - 18, Math.max(0, y - 15), z - 18,
                    x + 19, y + 36, z + 19);
            Species species = SPECIES.get(landmark.kind);
            List<UnderworldCreature> loaded = world.getEntitiesWithinAABB(species.type, search);
            if (!loaded.isEmpty()) {
                active.put(landmark.kind, new WeakReference<>(loaded.get(0)));
                continue;
            }
            UnderworldCreature inhabitant = species.factory.apply(world);
            if (findSpace(world, inhabitant, x, z, y, 4, false)) {
                if(landmark.kind == Kind.LUCIFER) {
                    inhabitant.rotationYaw = inhabitant.rotationYawHead = inhabitant.renderYawOffset = 90;
                }
                inhabitant.setHome(true);
                if (world.spawnEntityInWorld(inhabitant)) active.put(landmark.kind, new WeakReference<>(inhabitant));
            }
        }
    }

    private static void spawnAmbient(WorldServer world, UnderworldRegion region, Habitat habitat, int x, int y, int z,
                                     int available) {
        int sx = x + world.rand.nextInt(51) - 25, sz = z + world.rand.nextInt(51) - 25;
        int distance = Math.abs(sx - x) + Math.abs(sz - z);
        if (distance < 10 || distance > 39 || UnderworldRegion.at(sx, sz) != region ||
                !world.blockExists(sx, y, sz)) return;
        if (region == UnderworldRegion.GREED) {
            spawnWeights(world, sx, y, sz, available);
            return;
        }

        Kind kind = Kind.CONDEMNED_SOUL;
        SoulStyle style = habitat.punishment;
        if (region == UnderworldRegion.VIOLENCE_MIDDLE) {
            kind = world.rand.nextInt(3) == 0 ? Kind.HARPY : Kind.LIVING_TREE;
        } else if (habitat.creature != null && (style == null || world.rand.nextInt(3) == 0)) {
            kind = habitat.creature;
        } else if (habitat.secondaryPunishment != null && world.rand.nextBoolean()) {
            style = habitat.secondaryPunishment;
        }
        if (kind == Kind.CENTAUR && (sx < 4029 || sx > 4167)) return;
        UnderworldCreature creature = SPECIES.get(kind).factory.apply(world);
        if (kind == Kind.CONDEMNED_SOUL) creature.setSoul(style, world.rand.nextInt(2));
        if (!findSpace(world, creature, sx, sz, y, 1, true)) return;
        finishAmbientSpawn(world, creature);
    }

    private static void spawnWeights(WorldServer world, int x, int y, int z, int available) {
        if (available < 4) return;
        UnderworldCreature[] group = new UnderworldCreature[Math.min(available, 6)];
        for (int i = 0; i < group.length; i++) {
            Kind kind = i < 2 ? Kind.STONE_WEIGHT : Kind.CONDEMNED_SOUL;
            int faction = i % 2, direction = faction == 0 ? -1 : 1;
            int sx = x + direction * (i < 2 ? 4 : 7);
            int sz = z + (i < 4 ? 0 : direction * 2);
            UnderworldCreature member = SPECIES.get(kind).factory.apply(world);
            member.setSoul(SoulStyle.PUSHER, faction);
            if (!findSpace(world, member, sx, sz, y, 0, true)) return;
            group[i] = member;
        }
        for (UnderworldCreature member : group) finishAmbientSpawn(world, member);
    }

    private static void finishAmbientSpawn(WorldServer world, UnderworldCreature creature) {
        if (ForgeEventFactory.canEntitySpawn(creature, world, (float) creature.posX, (float) creature.posY, (float) creature.posZ)
                == Event.Result.DENY) return;
        creature.setHome(false);
        world.spawnEntityInWorld(creature);
    }

    private static boolean findSpace(WorldServer world, UnderworldCreature creature, int x, int z, int centerY,
                                     int horizontalRadius, boolean ambient) {
        SoulStyle style = creature.soulStyle();
        for (int radius = 0; radius <= horizontalRadius; radius++) {
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                int sx = x + dx, sz = z + dz;
                if (!world.blockExists(sx, centerY, sz)) continue;
                int vertical = ambient ? 14 : 7;
                for (int offset = 0; offset <= vertical * 2; offset++) {
                    int y = centerY + (offset % 2 == 0 ? -offset / 2 : (offset + 1) / 2);
                    if (y <= 1 || y + creature.height > 253 || !World.doesBlockHaveSolidTopSurface(world, sx, y - 1, sz)) continue;
                    if (!qualifiesSite(world, style, sx, y, sz, ambient)) continue;
                    creature.setLocationAndAngles(sx + .5, y, sz + .5, world.rand.nextFloat() * 360F, 0F);
                    AxisAlignedBB bounds = creature.boundingBox;
                    if (!world.checkChunksExist(MathHelper.floor_double(bounds.minX), 0, MathHelper.floor_double(bounds.minZ),
                            MathHelper.floor_double(bounds.maxX), 255, MathHelper.floor_double(bounds.maxZ))) continue;
                    if (!world.func_147461_a(bounds).isEmpty() || !world.checkNoEntityCollision(bounds)) continue;
                    if (!style.fixed() && world.isAnyLiquid(bounds)) continue;
                    if (style == SoulStyle.SUBMERGED || style == SoulStyle.BLOODBOUND || style == SoulStyle.SEWAGE ||
                            style == SoulStyle.PITCH) floatInPool(world, creature, sx, y, sz, style);
                    if (style.ordinal() >= SoulStyle.CAINA.ordinal() && ambient)
                        creature.setPosition(creature.posX, y - Math.min(.94, .39 + (style.ordinal() - SoulStyle.CAINA.ordinal()) * .21),
                                creature.posZ);
                    if (creature.kind() == Kind.LUCIFER) creature.setPosition(creature.posX, y - 1.9, creature.posZ);
                    return true;
                }
            }
        }
        return false;
    }

    private static void floatInPool(World world, UnderworldCreature creature, int x, int floorY, int z, SoulStyle style) {
        Block pool = world.getBlock(x, floorY, z);
        if (!pool.getMaterial().isLiquid()) return;
        int surface = floorY;
        while (surface < 252 && world.getBlock(x, surface + 1, z) == pool) ++surface;
        creature.setPosition(creature.posX, Math.max(floorY, surface - (style == SoulStyle.SUBMERGED ? .85 : .3)), creature.posZ);
    }

    private static boolean qualifiesSite(World world, SoulStyle style, int x, int y, int z, boolean natural) {
        if (!natural) return true;
        Block block = world.getBlock(x, y, z);
        Block support = world.getBlock(x, y - 1, z);
        switch (style) {
            case SUBMERGED: return block == WorldProviderUnderworld.riverWater;
            case BLOODBOUND: return block == WorldProviderUnderworld.blood;
            case SEWAGE: return block == WorldProviderUnderworld.sewage;
            case PITCH: return block == WorldProviderUnderworld.pitch;
            case ENTOMBED: return world.getBlock(x, y + 2, z) == Blocks.nether_brick && block.isAir(world, x, y, z);
            case INVERTED: return Math.abs(Math.floorMod(x, 9) - 4) <= 1 && Math.abs(Math.floorMod(z, 9) - 4) <= 1 &&
                    y + 6 <= UnderworldRegion.floorOfRoad(x) && support == Blocks.netherrack;
            case CAINA: case ANTENORA: case PTOLOMEA: case JUDECCA:
                return support == Blocks.ice || support == Blocks.packed_ice;
            default: return !block.getMaterial().isLiquid();
        }
    }
}

