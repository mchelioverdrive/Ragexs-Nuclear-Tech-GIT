package com.hbm.core;

import cpw.mods.fml.common.FMLLog;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Forge 1.7.10 has no event for the vanilla hunger and natural regeneration update. */
public final class UnderworldFoodTransformer implements IClassTransformer {
    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if(bytes == null || !"net.minecraft.util.FoodStats".equals(transformedName)) return bytes;
        ClassReader reader = new ClassReader(bytes);
        ClassNode owner = new ClassNode();
        reader.accept(owner, 0);
        for(MethodNode method : owner.methods) {
            boolean mapped = ("onUpdate".equals(method.name) || "func_75118_a".equals(method.name))
                    && "(Lnet/minecraft/entity/player/EntityPlayer;)V".equals(method.desc);
            if(!mapped && !("a".equals(method.name) && "(Lyz;)V".equals(method.desc))) continue;
            LabelNode vanilla = new LabelNode();
            InsnList guard = new InsnList();
            guard.add(new VarInsnNode(Opcodes.ALOAD, 1));
            guard.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/hbm/world/underworld/UnderworldHunger",
                    "skipVanillaUpdate", "(Ljava/lang/Object;)Z", false));
            guard.add(new JumpInsnNode(Opcodes.IFEQ, vanilla));
            guard.add(new InsnNode(Opcodes.RETURN));
            guard.add(vanilla);
            guard.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            method.instructions.insert(guard);
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            owner.accept(writer);
            return writer.toByteArray();
        }
        FMLLog.warning("[HBM] Could not install the Underworld hunger restriction in FoodStats");
        return bytes;
    }
}
