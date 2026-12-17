package com.hbm.core;

import cpw.mods.fml.common.FMLLog;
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

/** Installs a model-view contribution at the 1.7.10 renderer's camera setup, after mouse picking. */
public final class CocytusCameraTransformer implements IClassTransformer {
    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if(bytes == null || !"net.minecraft.client.renderer.EntityRenderer".equals(transformedName)) return bytes;

        ClassReader reader = new ClassReader(bytes);
        ClassNode renderer = new ClassNode();
        reader.accept(renderer, 0);
        for(MethodNode method : renderer.methods) {
            if(!"(FI)V".equals(method.desc) || !matches(method.name, "setupCameraTransform", "func_78479_a", "a")) continue;
            for(AbstractInsnNode instruction : method.instructions.toArray()) {
                if(!(instruction instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) instruction;
                if(!renderer.name.equals(call.owner) || !"(F)V".equals(call.desc)
                        || !matches(call.name, "orientCamera", "func_78467_g", "h")) continue;

                InsnList apply = new InsnList();
                apply.add(new VarInsnNode(Opcodes.FLOAD, 1));
                apply.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/hbm/world/underworld/CocytusAtmosphere",
                        "applyCamera", "(F)V", false));
                method.instructions.insertBefore(call, apply);
                ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
                renderer.accept(writer);
                return writer.toByteArray();
            }
        }
        FMLLog.warning("[HBM] Could not install the Cocytus camera effect in EntityRenderer");
        return bytes;
    }

    private static boolean matches(String name, String mcp, String srg, String notch) {
        return name.equals(mcp) || name.equals(srg) || name.equals(notch);
    }
}
