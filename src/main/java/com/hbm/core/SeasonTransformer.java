package com.hbm.core;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Forge 1.7.10 has no contextual hooks for these crop rolls, precipitation checks, or blended colors. */
public final class SeasonTransformer implements IClassTransformer {
    private static final String WORLD = "net.minecraft.world.World";
    private static final String WORLD_SERVER = "net.minecraft.world.WorldServer";
    private static final String RENDERER = "net.minecraft.client.renderer.EntityRenderer";
    private static final String BIOME = "net/minecraft/world/biome/BiomeGenBase";
    private static final String RANDOM = "java/util/Random";
    private static final String CLIENT = "com/hbm/world/season/SeasonClient";
    private static final String WEATHER = "com/hbm/world/season/SeasonWeather";
    private static final String SEASONS = "com/hbm/world/season/Seasons";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final String SNOW = "(IIIZ)Z";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if(bytes == null) return null;
        int expected = expectedHooks(transformedName);
        if(expected == 0) return bytes;
        if(FMLLaunchHandler.side() == Side.SERVER && !transformedName.equals(WORLD)
                && !transformedName.equals(WORLD_SERVER) && !isCrop(transformedName)) return bytes;
        ClassReader reader = new ClassReader(bytes);
        ClassNode type = new ClassNode();
        reader.accept(type, 0);
        int hooks = 0;
        for(MethodNode method : type.methods) {
            hooks += patch(transformedName, type.name, method);
        }
        if(hooks != expected) {
            FMLLog.warning("[HBM] Seasons expected %d hooks in %s but found %d. Keeping its original behavior.",
                    expected, transformedName, hooks);
            return bytes;
        }
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        type.accept(writer);
        return writer.toByteArray();
    }

    private static int expectedHooks(String type) {
        switch(type) {
            case WORLD: return 4;
            case WORLD_SERVER:
            case RENDERER: return 3;
            case "net.minecraft.block.BlockCrops":
            case "net.minecraft.block.BlockStem":
            case "net.minecraft.block.BlockCocoa":
            case "net.minecraft.block.BlockGrass":
            case "net.minecraft.block.BlockTallGrass":
            case "net.minecraft.block.BlockDoublePlant":
            case "net.minecraft.block.BlockLeaves":
            case "net.minecraft.block.BlockOldLeaf":
            case "net.minecraft.block.BlockVine": return 1;
            default: return 0;
        }
    }

    private static int patch(String type, String owner, MethodNode method) {
        if(type.equals(WORLD)) {
            if(matches(owner, method.name, method.desc, "canSnowAtBody", "canSnowAtBody", SNOW)) {
                return replace(method, BIOME, "getFloatTemperature", "func_150564_a", "(III)F",
                        WEATHER, "snowTemperature", "(" + OBJECT + "III" + OBJECT + ")F", world(), false);
            }
            if(matches(owner, method.name, method.desc, "canLightningStrikeAt", "func_72951_B", "(III)Z")) {
                return snowCheck(method, owner) + canRain(method, WEATHER, world())
                        + replace(method, BIOME, "getEnableSnow", "func_76746_c", "()Z",
                                WEATHER, "nativeSnowFlag", "(" + OBJECT + OBJECT + ")Z", world(), false);
            }
        } else if(type.equals(WORLD_SERVER)) {
            if(matches(owner, method.name, method.desc, "func_147456_g", "func_147456_g", "()V")) {
                return snowCheck(method, owner) + canRain(method, WEATHER, world())
                        + replace(method, "net/minecraft/block/Block", "fillWithRain", "func_149639_l",
                                "(Lnet/minecraft/world/World;III)V", WEATHER, "fillWithRain",
                                "(" + OBJECT + OBJECT + "III)V", null, false);
            }
        } else if(type.equals(RENDERER)) {
            boolean particles = matches(owner, method.name, method.desc, "addRainParticles", "func_78484_h", "()V");
            if(particles || matches(owner, method.name, method.desc, "renderRainSnow", "func_78474_d", "(F)V")) {
                return replace(method, BIOME, "getFloatTemperature", "func_150564_a", "(III)F",
                        CLIENT, "precipitationTemperature", "(" + OBJECT + "III)F", null, false)
                        + (particles ? canRain(method, CLIENT, null) : 0);
            }
        } else if(isCrop(type) && matches(owner, method.name, method.desc, "updateTick", "func_149674_a",
                "(Lnet/minecraft/world/World;IIILjava/util/Random;)V")) {
            InsnList args = renderAccess();
            args.add(new VarInsnNode(Opcodes.ILOAD, 2));
            args.add(new VarInsnNode(Opcodes.ILOAD, 4));
            // For stems the first roll controls growth. A second roll chooses the fruit's direction.
            return replace(method, RANDOM, "nextInt", "nextInt", "(I)I", SEASONS, "cropRoll",
                    "(Ljava/util/Random;I" + OBJECT + "II)I", args, true);
        } else if(matches(owner, method.name, method.desc, "colorMultiplier", "func_149720_d",
                "(Lnet/minecraft/world/IBlockAccess;III)I")) {
            if(type.equals("net.minecraft.block.BlockOldLeaf")) return birch(method);
            String signature = "(" + OBJECT + "III" + OBJECT + ")I";
            return replace(method, BIOME, "getBiomeGrassColor", "func_150558_b", "(III)I",
                    CLIENT, "grass", signature, renderAccess(), false)
                    + replace(method, BIOME, "getBiomeFoliageColor", "func_150571_c", "(III)I",
                            CLIENT, "foliage", signature, renderAccess(), false);
        }
        return 0;
    }

    private static boolean isCrop(String type) {
        return type.equals("net.minecraft.block.BlockCrops") || type.equals("net.minecraft.block.BlockStem")
                || type.equals("net.minecraft.block.BlockCocoa");
    }

    private static int birch(MethodNode method) {
        for(AbstractInsnNode instruction : method.instructions.toArray()) {
            if(!(instruction instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode) instruction;
            if(!matches(call.owner, call.name, call.desc, "getFoliageColorBirch", "func_77469_b", "()I")) continue;
            InsnList args = renderAccess();
            args.add(new VarInsnNode(Opcodes.ILOAD, 2));
            args.add(new VarInsnNode(Opcodes.ILOAD, 4));
            args.add(new MethodInsnNode(Opcodes.INVOKESTATIC, CLIENT, "birch", "(I" + OBJECT + "II)I", false));
            method.instructions.insert(instruction, args);
            return 1;
        }
        return 0;
    }

    private static int snowCheck(MethodNode method, String owner) {
        return replace(method, mappedOwner(owner), "canSnowAt", "func_147478_e", SNOW,
                WEATHER, "canSnowAt", "(" + OBJECT + "IIIZ)Z", null, false);
    }

    private static int canRain(MethodNode method, String target, InsnList args) {
        String signature = args == null ? "(" + OBJECT + ")Z" : "(" + OBJECT + OBJECT + ")Z";
        return replace(method, BIOME, "canSpawnLightningBolt", "func_76738_d", "()Z",
                target, "canRain", signature, args, false);
    }

    private static InsnList world() {
        InsnList args = new InsnList();
        args.add(new VarInsnNode(Opcodes.ALOAD, 0));
        return args;
    }

    private static InsnList renderAccess() {
        InsnList args = new InsnList();
        args.add(new VarInsnNode(Opcodes.ALOAD, 1));
        return args;
    }

    private static int replace(MethodNode method, String owner, String mcp, String srg, String descriptor,
            String target, String hook, String signature, InsnList args, boolean firstOnly) {
        int count = 0;
        for(AbstractInsnNode instruction : method.instructions.toArray()) {
            if(!(instruction instanceof MethodInsnNode)) continue;
            MethodInsnNode call = (MethodInsnNode) instruction;
            if(!owner.equals(mappedOwner(call.owner)) || !matches(call.owner, call.name, call.desc, mcp, srg, descriptor)) continue;
            if(args != null) {
                for(AbstractInsnNode arg : args.toArray()) method.instructions.insertBefore(call, arg.clone(null));
            }
            method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, target, hook, signature, false));
            count++;
            if(firstOnly) break;
        }
        return count;
    }

    private static boolean matches(String owner, String name, String desc, String mcp, String srg, String descriptor) {
        FMLDeobfuscatingRemapper remapper = FMLDeobfuscatingRemapper.INSTANCE;
        return descriptor.equals(remapper.mapMethodDesc(desc))
                && (name.equals(mcp) || name.equals(srg) || srg.equals(remapper.mapMethodName(owner, name, desc)));
    }

    private static String mappedOwner(String owner) {
        return FMLDeobfuscatingRemapper.INSTANCE.map(owner);
    }
}
