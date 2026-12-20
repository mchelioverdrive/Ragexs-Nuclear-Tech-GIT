package com.hbm.core;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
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

/** Forge block notifications can be suppressed during population and by caller flags. */
public final class RadiationChunkTransformer implements IClassTransformer {

	@Override
	public byte[] transform(String name, String transformedName, byte[] bytes) {
		if(bytes == null || !"net.minecraft.world.chunk.Chunk".equals(transformedName)) return bytes;
		ClassReader reader = new ClassReader(bytes);
		ClassNode node = new ClassNode();
		reader.accept(node, 0);
		int patched = 0;
		for(MethodNode method : node.methods) {
			FMLDeobfuscatingRemapper remapper = FMLDeobfuscatingRemapper.INSTANCE;
			String mapped = remapper.mapMethodName(node.name, method.name, method.desc);
			String descriptor = remapper.mapMethodDesc(method.desc);
			boolean writesBlock = mapped.equals("func_150807_a") && descriptor.equals("(IIILnet/minecraft/block/Block;I)Z");
			boolean writesMetadata = (mapped.equals("func_76589_b") || mapped.equals("setBlockMetadata"))
					&& descriptor.equals("(IIII)Z");
			if(!writesBlock && !writesMetadata) continue;
			for(AbstractInsnNode insn : method.instructions.toArray()) {
				if(insn.getOpcode() != Opcodes.IRETURN) continue;
				InsnList call = new InsnList();
				call.add(new VarInsnNode(Opcodes.ALOAD, 0));
				call.add(new VarInsnNode(Opcodes.ILOAD, 1));
				call.add(new VarInsnNode(Opcodes.ILOAD, 2));
				call.add(new VarInsnNode(Opcodes.ILOAD, 3));
				call.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/hbm/handler/radiation/ChunkRadiationManager",
						"onChunkMutation", "(ZLjava/lang/Object;III)Z", false));
				method.instructions.insertBefore(insn, call);
			}
			patched++;
		}
		if(patched != 2) FMLLog.warning("[HBM] Radiation installed %d of 2 chunk mutation hooks.", patched);
		if(patched == 0) return bytes;
		ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
		node.accept(writer);
		return writer.toByteArray();
	}
}
