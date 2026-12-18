package com.hbm.core;

import cpw.mods.fml.common.FMLLog;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Hooks the Forge 1.7.10 server paths that have no cancellable event. */
public final class UnderworldRestrictionTransformer implements IClassTransformer, Opcodes {
    private static final String PLAYER = "net.minecraft.entity.player.EntityPlayerMP";
    private static final String MANAGER = "net.minecraft.server.management.ServerConfigurationManager";
    private static final String GAME_MODE_MANAGER = "net.minecraft.server.management.ItemInWorldManager";
    private static final String HOOKS = "com/hbm/world/underworld/UnderworldRestrictions";
    private static final String PLAYER_DESC = "Lnet/minecraft/entity/player/EntityPlayerMP;";
    private static final String MODE_DESC = "Lnet/minecraft/world/WorldSettings$GameType;";
    private static final String TELEPORTER_DESC = "Lnet/minecraft/world/Teleporter;";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        boolean player = PLAYER.equals(transformedName);
        boolean gameMode = GAME_MODE_MANAGER.equals(transformedName);
        if(bytes == null || !player && !gameMode && !MANAGER.equals(transformedName)) return bytes;
        ClassReader reader = new ClassReader(bytes);
        ClassNode owner = new ClassNode();
        reader.accept(owner, 0);
        int installed = 0;
        for(MethodNode method : owner.methods) {
            if(player ? patchPlayer(method) : gameMode ? patchGameMode(owner, method) : patchManager(method)) ++installed;
        }
        int expected = player ? 4 : gameMode ? 1 : 3;
        if(installed != expected)
            FMLLog.severe("[HBM] Incomplete Underworld restriction hooks in %s (%d installed)", transformedName, installed);
        if(installed == 0) return bytes;
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        owner.accept(writer);
        return writer.toByteArray();
    }

    private static boolean patchGameMode(ClassNode owner, MethodNode method) {
        if(!matches(method, "setGameType", "func_73076_a", "a", "(" + MODE_DESC + ")V", "(Lahk;)V")) return false;
        boolean obfuscated = method.desc.equals("(Lahk;)V");
        String field = obfuscated ? "b" : "field_73090_b";
        if(!obfuscated && owner.fields.stream().anyMatch(candidate -> candidate.name.equals("thisPlayerMP"))) field = "thisPlayerMP";
        InsnList entry = new InsnList();
        entry.add(new VarInsnNode(ALOAD, 0));
        entry.add(new FieldInsnNode(GETFIELD, owner.name, field, obfuscated ? "Lmw;" : PLAYER_DESC));
        entry.add(new VarInsnNode(ALOAD, 1));
        finishGuard(method, entry, "blocksActiveGameMode", "(Ljava/lang/Object;Ljava/lang/Object;)Z", RETURN);
        return true;
    }

    private static boolean patchPlayer(MethodNode method) {
        if(matches(method, "canCommandSenderUseCommand", "func_70003_b", "a", "(ILjava/lang/String;)Z", "(ILjava/lang/String;)Z")) {
            guard(method, "blocksPermission", "(Ljava/lang/Object;I)Z", 0, ILOAD, IRETURN);
        } else if(matches(method, "setGameType", "func_71033_a", "a", "(" + MODE_DESC + ")V", "(Lahk;)V")) {
            guard(method, "blocksGameMode", "(Ljava/lang/Object;Ljava/lang/Object;)Z", 0, ALOAD, RETURN);
        } else if(matches(method, "travelToDimension", "func_71027_c", "b", "(I)V", "(I)V")) {
            guard(method, "blocksTransfer", "(Ljava/lang/Object;)Z", 0, 0, RETURN);
        } else if(matches(method, "setPositionAndUpdate", "func_70634_a", "a", "(DDD)V", "(DDD)V")) {
            guard(method, "confined", "(Ljava/lang/Object;)Z", 0, 0, RETURN);
        } else return false;
        return true;
    }

    private static boolean patchManager(MethodNode method) {
        if(matches(method, "transferPlayerToDimension", "func_72356_a", "a", "(" + PLAYER_DESC + "I)V", "(Lmw;I)V")
                || matches(method, "transferPlayerToDimension", "transferPlayerToDimension", "transferPlayerToDimension",
                "(" + PLAYER_DESC + "I" + TELEPORTER_DESC + ")V", "(Lmw;ILahp;)V")) {
            guard(method, "blocksTransfer", "(Ljava/lang/Object;)Z", 1, 0, RETURN);
        } else if(matches(method, "respawnPlayer", "func_72368_a", "a", "(" + PLAYER_DESC + "IZ)" + PLAYER_DESC, "(Lmw;IZ)Lmw;")
                || matches(method, "recreatePlayerEntity", "func_72368_a", "a", "(" + PLAYER_DESC + "IZ)" + PLAYER_DESC, "(Lmw;IZ)Lmw;")) {
            InsnList redirect = new InsnList();
            redirect.add(new VarInsnNode(ALOAD, 1));
            redirect.add(new VarInsnNode(ILOAD, 2));
            redirect.add(new MethodInsnNode(INVOKESTATIC, HOOKS, "respawnDimension", "(Ljava/lang/Object;I)I", false));
            redirect.add(new VarInsnNode(ISTORE, 2));
            method.instructions.insert(redirect);
        } else return false;
        return true;
    }

    private static boolean matches(MethodNode method, String mcp, String srg, String obfuscated, String descriptor, String obfuscatedDescriptor) {
        return (method.name.equals(mcp) || method.name.equals(srg)) && method.desc.equals(descriptor)
                || method.name.equals(obfuscated) && method.desc.equals(obfuscatedDescriptor);
    }

    private static void guard(MethodNode method, String hook, String descriptor, int playerSlot, int argumentOpcode, int returnOpcode) {
        InsnList entry = new InsnList();
        entry.add(new VarInsnNode(ALOAD, playerSlot));
        if(argumentOpcode != 0) entry.add(new VarInsnNode(argumentOpcode, playerSlot + 1));
        finishGuard(method, entry, hook, descriptor, returnOpcode);
    }

    private static void finishGuard(MethodNode method, InsnList entry, String hook, String descriptor, int returnOpcode) {
        LabelNode original = new LabelNode();
        entry.add(new MethodInsnNode(INVOKESTATIC, HOOKS, hook, descriptor, false));
        entry.add(new JumpInsnNode(IFEQ, original));
        if(returnOpcode == IRETURN) entry.add(new InsnNode(ICONST_0));
        entry.add(new InsnNode(returnOpcode));
        entry.add(original);
        entry.add(new FrameNode(F_SAME, 0, null, 0, null));
        method.instructions.insert(entry);
    }
}
