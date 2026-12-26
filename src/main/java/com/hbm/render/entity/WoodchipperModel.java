package com.hbm.render.entity;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.hbm.entity.mob.EntityPigeon;
import com.hbm.handler.restraint.WoodchipperAnimal;
import com.hbm.handler.restraint.WoodchipperStage;
import com.hbm.render.model.ModelMoonCow;
import com.hbm.render.model.ModelPigeon;
import com.hbm.render.model.ModelSquirrel;
import com.hbm.render.model.MythologyModels;
import com.hbm.util.RenderUtil;

import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBat;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelChicken;
import net.minecraft.client.model.ModelHorse;
import net.minecraft.client.model.ModelOcelot;
import net.minecraft.client.model.ModelQuadruped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelWolf;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import static com.hbm.handler.restraint.WoodchipperStage.*;

/** Maps the renderer's own joints to cuts. No animal textures or cuboids are synthesized. */
@SideOnly(Side.CLIENT)
public final class WoodchipperModel {
    private static final float PIXEL = 1F / 16F;
    private static final Field PASS = ReflectionHelper.findField(RendererLivingEntity.class, "renderPassModel", "field_77046_h");
    private static final Field LIST = ReflectionHelper.findField(ModelRenderer.class, "displayList", "field_78811_r");
    private static final Field TEXTURES = ReflectionHelper.findField(TextureManager.class, "mapTextureObjects", "field_110585_a");
    private static final Method SKIN = ReflectionHelper.findMethod(Render.class, null,
            new String[] {"getEntityTexture", "func_110775_a"}, Entity.class);
    private static final Method SCALE = rendererMethod("preRenderCallback", "func_77041_b", EntityLivingBase.class, float.class);
    private static final Method AGE = rendererMethod("handleRotationFloat", "func_77044_a", EntityLivingBase.class, float.class);
    private static final Method LAYER = rendererMethod("shouldRenderPass", "func_77032_a", EntityLivingBase.class, int.class, float.class);
    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);
    // Renderers share models across animals, but each captive can have a different set of attachments.
    private static final Map<EntityLivingBase, WoodchipperModel> LIVE = new WeakHashMap<>();
    private static final RenderBlocks BLOCKS = new RenderBlocks();
    private static final ResourceLocation GLASS = new ResourceLocation("hbm:textures/blocks/glass_boron.png");

    private static Method rendererMethod(String name, String srg, Class<?>... args) {
        return ReflectionHelper.findMethod(RendererLivingEntity.class, null, new String[] {name, srg}, args);
    }

    private final ModelBase model;
    private WoodchipperModel overlay;
    private final List<Joint> joints = new ArrayList<>();
    private final Map<ModelRenderer, ModelRenderer> parents = new IdentityHashMap<>();

    private static final class Joint {
        final ModelRenderer root;
        final WoodchipperStage stage;
        final int piece;

        Joint(ModelRenderer root, WoodchipperStage stage, int piece) {
            this.root = root;
            this.stage = stage;
            this.piece = piece;
        }
    }

    private void group(WoodchipperStage stage, int piece, int... indices) {
        for(int index : indices) joints.add(new Joint((ModelRenderer) model.boxList.get(index), stage, piece));
    }

    private void pair(WoodchipperStage stage, int left, int right) {
        group(stage, 0, left);
        group(stage, 1, right);
    }

    private WoodchipperModel(ModelBase model, EntityLivingBase entity) {
        this.model = model;
        for(Object object : model.boxList) {
            ModelRenderer root = (ModelRenderer) object;
            if(root.childModels != null) for(Object child : root.childModels) parents.put((ModelRenderer) child, root);
        }
        // Use the active fields. Cows and sheep leave unused superclass boxes in boxList.
        if(model instanceof ModelQuadruped) {
            ModelQuadruped quad = (ModelQuadruped) model;
            joints.add(new Joint(quad.leg1, LEGS, 0));
            joints.add(new Joint(quad.leg2, LEGS, 1));
            joints.add(new Joint(quad.leg3, ARMS, 0));
            joints.add(new Joint(quad.leg4, ARMS, 1));
            joints.add(new Joint(quad.body, TORSO, 0));
            joints.add(new Joint(quad.head, HEAD, 0));
        } else if(model instanceof ModelChicken) {
            group(HEAD, 0, 0, 1, 2);
            group(TORSO, 0, 3);
            pair(LEGS, 4, 5);
            pair(ARMS, 6, 7);
        } else if(model instanceof ModelWolf) {
            group(HEAD, 0, 0);
            group(TORSO, 0, 1, 2, 7);
            pair(LEGS, 3, 4);
            pair(ARMS, 5, 6);
        } else if(model instanceof ModelOcelot) {
            group(HEAD, 0, 0);
            group(TORSO, 0, 1, 2, 3);
            pair(LEGS, 4, 5);
            pair(ARMS, 6, 7);
        } else if(model instanceof ModelBat) {
            group(HEAD, 0, 0);
            group(TORSO, 0, 3);
            pair(ARMS, 4, 6);
        } else if(model instanceof ModelHorse && entity instanceof EntityHorse) {
            horse((EntityHorse) entity);
        } else if(model instanceof ModelSquirrel) {
            group(TORSO, 0, 1, 2, 14);
            group(HEAD, 0, 3);
            pair(LEGS, 12, 13);
            pair(ARMS, 10, 11);
        } else if(model instanceof ModelPigeon && entity instanceof EntityPigeon) {
            group(HEAD, 0, 0, 1);
            group(TORSO, 0, ((EntityPigeon) entity).isFat() ? 3 : 2, 4, 5);
            pair(LEGS, 6, 7);
            pair(ARMS, 8, 9);
        } else if(model instanceof MythologyModels.GoldenRam) {
            group(TORSO, 0, 2, 4, 5);
            group(HEAD, 0, 3);
            pair(LEGS, 25, 29);
            pair(ARMS, 17, 21);
            group(ARMS, 2, 39);
            group(ARMS, 3, 58);
        } else {
            inferJoints();
        }
    }

    private void horse(EntityHorse horse) {
        // Each leg is three independent renderers. The mouth is already a child of the head.
        group(LEGS, 0, 4, 5, 6);
        group(LEGS, 1, 7, 8, 9);
        group(ARMS, 0, 10, 11, 12);
        group(ARMS, 1, 13, 14, 15);
        group(TORSO, 0, 0, 1, 2, 3);
        group(HEAD, 0, 16, 23, 36);
        if(horse.getHorseType() == 0) group(HEAD, 0, 19, 20);
        else group(HEAD, 0, 21, 22);
        if(horse.isAdultHorse() && horse.isChested()) group(TORSO, 0, 24, 25);
        if(horse.isAdultHorse() && horse.isHorseSaddled()) {
            group(TORSO, 0, 26, 27, 28, 29, 30, 31, 32);
            group(HEAD, 0, 33, 34, 37);
        }
    }

    /** Conventional animal models put the legs below the body, with the head at the negative Z end. */
    private void inferJoints() {
        List<ModelRenderer> roots = new ArrayList<>();
        for(Object object : model.boxList) {
            ModelRenderer part = (ModelRenderer) object;
            if(!parents.containsKey(part)) roots.add(part);
        }
        while(roots.size() == 1 && roots.get(0).cubeList.isEmpty() && roots.get(0).childModels != null) {
            ModelRenderer parent = roots.remove(0);
            for(Object child : parent.childModels) roots.add((ModelRenderer) child);
        }
        if(roots.size() < 2) return;
        ModelRenderer body = roots.get(0);
        for(ModelRenderer part : roots) if(volume(part) > volume(body)) body = part;
        float mid = body.rotationPointY;
        int legs = 0, front = 0;
        for(ModelRenderer part : roots) {
            if(part == body) joints.add(new Joint(part, TORSO, 0));
            else if(part.boxName != null && part.boxName.equalsIgnoreCase("head")) joints.add(new Joint(part, HEAD, 0));
            else if(part.rotationPointY > mid + 1F) {
                boolean rear = part.rotationPointZ >= body.rotationPointZ;
                joints.add(new Joint(part, rear ? LEGS : ARMS, rear ? legs++ : front++));
            } else if(part.rotationPointZ < body.rotationPointZ - 1F) joints.add(new Joint(part, HEAD, 0));
            else if(Math.abs(part.rotationPointX - body.rotationPointX) > 1F) joints.add(new Joint(part, ARMS, front++));
            else joints.add(new Joint(part, TORSO, 0));
        }
    }

    private static float volume(ModelRenderer part) {
        float volume = 0F;
        for(Object cube : part.cubeList) {
            ModelBox box = (ModelBox) cube;
            volume += (box.posX2 - box.posX1) * (box.posY2 - box.posY1) * (box.posZ2 - box.posZ1);
        }
        return volume;
    }

    static void hide(RendererLivingEntity renderer, ModelBase main, EntityLivingBase entity, WoodchipperAnimal animal,
            float depth, List<ModelRenderer> hidden) throws IllegalAccessException {
        if(depth < animal.depth(animal.next(0F))) return;
        WoodchipperModel layout = LIVE.get(entity);
        if(layout == null || layout.model != main) {
            layout = new WoodchipperModel(main, entity);
            LIVE.put(entity, layout);
        }
        layout.hide(animal, depth, hidden);
        ModelBase pass = (ModelBase) PASS.get(renderer);
        if(pass != null && pass != main) {
            if(layout.overlay == null || layout.overlay.model != pass) layout.overlay = new WoodchipperModel(pass, entity);
            layout.overlay.hide(animal, depth, hidden);
        }
    }

    private void hide(WoodchipperAnimal animal, float depth, List<ModelRenderer> hidden) {
        for(Joint joint : joints) {
            if(joint.root.showModel && depth >= animal.depth(joint.stage)) {
                joint.root.showModel = false;
                hidden.add(joint.root);
            }
        }
    }

    /** Freeze the native pose, texture and tint once at ejection. Display lists remain owned by Minecraft. */
    public static List<Piece> cut(RendererLivingEntity renderer, ModelBase main, EntityLivingBase entity,
            WoodchipperStage stage) throws ReflectiveOperationException {
        Map<Integer, Piece> pieces = new LinkedHashMap<>();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT
                | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glLoadIdentity();
            GL11.glColorMask(false, false, false, false);
            GL11.glDepthMask(false);
            SCALE.invoke(renderer, entity, 0F);
            float age = (Float) AGE.invoke(renderer, entity, 0F);
            ResourceLocation skin = (ResourceLocation) SKIN.invoke(renderer, entity);
            if(skin == null) return new ArrayList<>();
            new WoodchipperModel(main, entity).capture(entity, stage, age, skin, new float[] {1, 1, 1}, pieces);
            for(int i = 0; i < 4; i++) {
                GL11.glColor4f(1F, 1F, 1F, 1F);
                if((Integer) LAYER.invoke(renderer, entity, i, 0F) <= 0) continue;
                ModelBase layer = (ModelBase) PASS.get(renderer);
                ResourceLocation texture = boundTexture();
                if(layer == null || texture == null) continue;
                MATRIX.clear();
                GL11.glGetFloat(GL11.GL_CURRENT_COLOR, MATRIX);
                float[] tint = {MATRIX.get(0), MATRIX.get(1), MATRIX.get(2)};
                new WoodchipperModel(layer, entity).capture(entity, stage, age, texture, tint, pieces);
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
        return new ArrayList<>(pieces.values());
    }

    private static ResourceLocation boundTexture() throws IllegalAccessException {
        int id = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        Map<?, ?> textures = (Map<?, ?>) TEXTURES.get(Minecraft.getMinecraft().getTextureManager());
        for(Map.Entry<?, ?> entry : textures.entrySet()) {
            if(((ITextureObject) entry.getValue()).getGlTextureId() == id) return (ResourceLocation) entry.getKey();
        }
        return null;
    }

    private void capture(EntityLivingBase entity, WoodchipperStage stage, float age, ResourceLocation skin,
            float[] tint, Map<Integer, Piece> pieces) throws IllegalAccessException {
        boolean child = model.isChild, riding = model.isRiding;
        float swing = model.onGround;
        model.isChild = entity.isChild();
        model.isRiding = false;
        model.onGround = 0F;
        try {
            model.setLivingAnimations(entity, 0F, 0F, 0F);
            // Standard models can pose without a redundant draw. Bats and custom models pose inside render().
            if(model instanceof ModelQuadruped || model instanceof ModelChicken || model instanceof ModelHorse
                    || model instanceof ModelOcelot || model instanceof ModelPigeon) {
                model.setRotationAngles(0F, 0F, age, 0F, 0F, PIXEL, entity);
            } else {
                Minecraft.getMinecraft().getTextureManager().bindTexture(skin);
                model.render(entity, 0F, 0F, age, 0F, 0F, PIXEL);
            }
            for(Joint joint : joints) {
                if(joint.stage != stage || !joint.root.showModel || joint.root.isHidden) continue;
                GL11.glPushMatrix();
                try {
                    if(model.isChild) childScale(entity, stage);
                    poseParents(joint.root);
                    Piece piece = pieces.computeIfAbsent(joint.piece, key -> new Piece());
                    captureTree(joint.root, piece, skin, tint);
                    if(stage == HEAD && model instanceof ModelMoonCow) piece.glass = matrix();
                    if(entity instanceof EntityMooshroom && !model.isChild && model instanceof ModelQuadruped) {
                        if(stage == HEAD) piece.mushroomHead = matrix();
                        if(stage == TORSO) piece.mushroomBack = true;
                    }
                } finally {
                    GL11.glPopMatrix();
                }
            }
        } finally {
            model.isChild = child;
            model.isRiding = riding;
            model.onGround = swing;
        }
    }

    private void childScale(EntityLivingBase entity, WoodchipperStage stage) {
        if(model instanceof ModelHorse && entity instanceof EntityHorse) {
            float size = ((EntityHorse) entity).getHorseSize();
            float scale = stage == HEAD ? 0.5F + size * size * 0.5F : size;
            boolean leg = stage == LEGS || stage == ARMS;
            GL11.glScalef(scale, leg ? 0.5F + 0.5F * size : scale, scale);
            GL11.glTranslatef(0F, (leg ? 0.95F : 1.35F) * (1F - size), 0F);
        } else if(model instanceof ModelQuadruped || model instanceof ModelChicken || model instanceof ModelWolf || model instanceof ModelOcelot) {
            // Juvenile heads and bodies have different native scales.
            float scale = stage == HEAD ? (model instanceof ModelOcelot ? 0.75F : 1F) : 0.5F;
            GL11.glScalef(scale, scale, scale);
        }
    }

    private void poseParents(ModelRenderer part) {
        ModelRenderer parent = parents.get(part);
        if(parent == null) return;
        poseParents(parent);
        pose(parent);
    }

    private void pose(ModelRenderer part) {
        if(model instanceof ModelWolf && (part == model.boxList.get(0) || part == model.boxList.get(7))) {
            // ModelWolf uses renderWithRotation for its head and tail.
            GL11.glTranslatef(part.rotationPointX * PIXEL, part.rotationPointY * PIXEL, part.rotationPointZ * PIXEL);
            GL11.glRotatef((float) Math.toDegrees(part.rotateAngleY), 0, 1, 0);
            GL11.glRotatef((float) Math.toDegrees(part.rotateAngleX), 1, 0, 0);
            GL11.glRotatef((float) Math.toDegrees(part.rotateAngleZ), 0, 0, 1);
        } else {
            GL11.glTranslatef(part.offsetX, part.offsetY, part.offsetZ);
            part.postRender(PIXEL);
        }
    }

    private void captureTree(ModelRenderer part, Piece piece, ResourceLocation skin, float[] tint) throws IllegalAccessException {
        if(!part.showModel || part.isHidden) return;
        pose(part);
        if(!part.cubeList.isEmpty()) piece.add(part, LIST.getInt(part), matrix(), skin, tint);
        if(part.childModels == null) return;
        for(Object child : part.childModels) {
            ModelRenderer node = (ModelRenderer) child;
            // Wings and legs attached to a trunk have their own ejection times.
            boolean separate = false;
            for(Joint joint : joints) if(joint.root == node) separate = true;
            if(separate) continue;
            GL11.glPushMatrix();
            try {
                captureTree(node, piece, skin, tint);
            } finally {
                GL11.glPopMatrix();
            }
        }
    }

    private static FloatBuffer matrix() {
        FloatBuffer result = BufferUtils.createFloatBuffer(16);
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, result);
        return result;
    }

    private static final class Draw {
        final int list;
        final FloatBuffer transform;
        final ResourceLocation texture;
        final float[] tint;

        Draw(int list, FloatBuffer transform, ResourceLocation texture, float[] tint) {
            this.list = list;
            this.transform = transform;
            this.texture = texture;
            this.tint = tint;
        }
    }

    public static final class Piece {
        private final List<Draw> draws = new ArrayList<>();
        private final float[] min = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
        private final float[] max = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        private FloatBuffer mushroomHead, glass;
        private boolean mushroomBack;

        private void add(ModelRenderer part, int list, FloatBuffer transform, ResourceLocation skin, float[] tint) {
            draws.add(new Draw(list, transform, skin, tint));
            for(Object cube : part.cubeList) {
                ModelBox box = (ModelBox) cube;
                for(int i = 0; i < 8; i++) {
                    float x = ((i & 1) == 0 ? box.posX1 : box.posX2) * PIXEL;
                    float y = ((i & 2) == 0 ? box.posY1 : box.posY2) * PIXEL;
                    float z = ((i & 4) == 0 ? box.posZ1 : box.posZ2) * PIXEL;
                    for(int axis = 0; axis < 3; axis++) {
                        float value = transform.get(axis) * x + transform.get(4 + axis) * y
                                + transform.get(8 + axis) * z + transform.get(12 + axis);
                        min[axis] = Math.min(min[axis], value);
                        max[axis] = Math.max(max[axis], value);
                    }
                }
            }
        }

        public boolean empty() { return draws.isEmpty(); }
        public float halfHeight() { return (max[1] - min[1]) / 2F; }
        public float halfDepth() { return (max[2] - min[2]) / 2F; }
        public float thickness() {
            return Math.max(0.05F, Math.min(0.64F, Math.min(max[0] - min[0], max[2] - min[2])));
        }

        public void render(TextureManager textures, float alpha) {
            GL11.glTranslatef(-(min[0] + max[0]) / 2F, -(min[1] + max[1]) / 2F, -(min[2] + max[2]) / 2F);
            ResourceLocation bound = null;
            for(Draw draw : draws) {
                if(draw.texture != bound) textures.bindTexture(draw.texture);
                bound = draw.texture;
                GL11.glColor4f(draw.tint[0], draw.tint[1], draw.tint[2], alpha);
                GL11.glPushMatrix();
                GL11.glMultMatrix(draw.transform);
                GL11.glCallList(draw.list);
                GL11.glPopMatrix();
            }
            if(glass != null) {
                textures.bindTexture(GLASS);
                GL11.glMultMatrix(glass);
                GL11.glTranslatef(0F, 0F, -0.25F);
                GL11.glScalef(0.7F, 0.7F, 0.7F);
                RenderUtil.renderBlock(Tessellator.instance);
            }
            if(mushroomBack || mushroomHead != null) {
                textures.bindTexture(TextureMap.locationBlocksTexture);
                if(mushroomHead != null) GL11.glMultMatrix(mushroomHead);
                GL11.glScalef(1F, -1F, 1F);
                if(mushroomBack) {
                    GL11.glTranslatef(0.2F, 0.4F, 0.5F);
                    GL11.glRotatef(42F, 0, 1, 0);
                    BLOCKS.renderBlockAsItem(Blocks.red_mushroom, 0, 1F);
                    GL11.glTranslatef(0.1F, 0F, -0.6F);
                    GL11.glRotatef(42F, 0, 1, 0);
                } else {
                    GL11.glTranslatef(0F, 0.75F, -0.2F);
                    GL11.glRotatef(12F, 0, 1, 0);
                }
                BLOCKS.renderBlockAsItem(Blocks.red_mushroom, 0, 1F);
            }
        }
    }
}
