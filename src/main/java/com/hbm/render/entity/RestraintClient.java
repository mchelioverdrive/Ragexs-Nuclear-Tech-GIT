package com.hbm.render.entity;

import java.lang.reflect.Field;
import java.nio.DoubleBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import com.hbm.blocks.machine.BlockRestraintDevice.Kind;
import com.hbm.handler.restraint.RestraintState;
import com.hbm.handler.restraint.Restraints;
import com.hbm.handler.restraint.WoodchipperAnimal;
import com.hbm.handler.restraint.WoodchipperStage;
import com.hbm.packet.PacketDispatcher;
import com.hbm.packet.toserver.RestraintInputPacket;
import com.hbm.particle.ParticleSpark;
import com.hbm.tileentity.machine.TileEntityRestraintDevice;
import com.hbm.tileentity.machine.TileEntityExecutionDevice;
import com.hbm.tileentity.machine.TileEntityWoodchipper;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelVillager;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** Cosmetic transforms only; authoritative position, AI and damage remain on the server. */
public final class RestraintClient {
    private static final Field MAIN_MODEL = ReflectionHelper.findField(RendererLivingEntity.class, "mainModel", "field_77045_g");
    private static final ResourceLocation TEXTURE = new ResourceLocation("hbm:textures/models/restraint/garments.png");
    private final Deque<Frame> frames = new ArrayDeque<Frame>();
    private final DoubleBuffer hopperPlane = BufferUtils.createDoubleBuffer(4);
    private final Map<Integer, EntityLivingBase> anchored = new HashMap<Integer, EntityLivingBase>();
    private float renderPartial;
    private EntityPlayer interactionPlayer;
    private World interactionWorld;
    private int interactionPress, interactionTarget, pulseDelay;
    private boolean sendingInput;
    private static EntityPlayer progressPlayer;
    private static World progressWorld;
    private static int progressPress, progressTarget, progressPercent;
    private static long progressUntil;
    private final ModelRenderer cuffs, jacket, sleeves, seatedLegs, outstretchedArms, spreadLegs;
    public RestraintClient() {
        ModelBase base = new ModelBase() { };
        base.textureWidth = base.textureHeight = 64;
        cuffs = new ModelRenderer(base); jacket = new ModelRenderer(base); sleeves = new ModelRenderer(base); seatedLegs = new ModelRenderer(base);
        outstretchedArms = new ModelRenderer(base); spreadLegs = new ModelRenderer(base);
        // Two open steel loops joined by a short chain.
        for(int x : new int[] {-4, 1}) {
            add(base, cuffs, 0, 32, x, 13, 5, 3, 1, 3);
            add(base, cuffs, 0, 32, x, 16, 5, 3, 1, 3);
            add(base, cuffs, 0, 32, x, 14, 5, 1, 2, 3);
            add(base, cuffs, 0, 32, x + 2, 14, 5, 1, 2, 3);
        }
        add(base, outstretchedArms, 0, 0, -16, 20, -2, 12, 4, 4);
        add(base, outstretchedArms, 0, 0, 4, 20, -2, 12, 4, 4);
        for(int side : new int[] {-1, 1}) {
            ModelRenderer leg = new ModelRenderer(base, 0, 0);
            leg.setRotationPoint(side * 2, 12, 0);
            leg.rotateAngleZ = side * 0.47F;
            leg.addBox(-2, -12, -2, 4, 12, 4);
            spreadLegs.addChild(leg);
        }
        add(base, cuffs, 0, 32, -1, 14, 6, 2, 1, 1);
        add(base, jacket, 0, 0, -4.5F, 12, -2.5F, 9, 12, 5);
        for(int y : new int[] {14, 18, 22}) add(base, jacket, 32, 0, -4.6F, y, -2.7F, 10, 1, 6);
        add(base, sleeves, 0, 0, -6, 16, 2, 12, 4, 4);
        add(base, sleeves, 0, 0, -5, 12, 3, 10, 4, 4);
        for(int x : new int[] {-4, 1}) {
            add(base, seatedLegs, 32, 0, x, 8, -1, 3, 3, 8);
            add(base, seatedLegs, 32, 0, x, 1, 4, 3, 7, 3);
            add(base, seatedLegs, 32, 0, x, 0, 3, 3, 2, 5);
        }
    }
    private static void add(ModelBase base, ModelRenderer parent, int u, int v, float x, float y, float z, int w, int h, int d) {
        ModelRenderer p = new ModelRenderer(base, u, v); p.addBox(x, y, z, w, h, d); parent.addChild(p);
    }
    private static final class Frame {
        EntityLivingBase entity;
        ModelBiped model;
        ModelVillager villager;
        List<ModelRenderer> hidden;
        float pitch, previousPitch;
        boolean leftArm, rightArm, leftLeg, rightLeg, chair, cross, wheel;
        float limb, previousLimb, swing;
        boolean intake, body, torsoProcessed, armsProcessed;
        float yaw, previousYaw, headYaw, previousHeadYaw;
        ItemStack held;
    }
    private static boolean rigid(RestraintState state) {
        return state.anchored && state.device;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void entityUse(EntityInteractEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        if(event.entityPlayer != client.thePlayer || !(event.target instanceof EntityLivingBase)
                || interactionPlayer != null || !useHeld(client)) return;
        ItemStack held = client.thePlayer.getHeldItem();
        if(!Restraints.isApplicationTool(held) && !Restraints.handlesEntityUse((EntityLivingBase) event.target, held)) return;
        interactionPlayer = client.thePlayer;
        interactionWorld = client.theWorld;
        interactionTarget = event.target.getEntityId();
        if(++interactionPress == 0) ++interactionPress;
        sendingInput = true;
        sendInput(true);
        pulseDelay = 2;
    }

    @SubscribeEvent public void suppressAirUse(PlayerInteractEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        if(event.entityPlayer != client.thePlayer || event.action != PlayerInteractEvent.Action.RIGHT_CLICK_AIR) return;
        Entity target = aimedEntity(client);
        ItemStack held = client.thePlayer.getHeldItem();
        // A canceled Forge entity interaction reports failure to vanilla. Suppress its second use packet,
        // which would copy the server's held stack while the restraint session is holding that stack.
        if(target instanceof EntityLivingBase && (Restraints.isApplicationTool(held)
                || Restraints.handlesEntityUse((EntityLivingBase) target, held))) event.setCanceled(true);
    }

    private static Entity aimedEntity(Minecraft client) {
        return client.objectMouseOver == null ? null : client.objectMouseOver.entityHit;
    }

    private static boolean useHeld(Minecraft client) {
        return client.currentScreen == null && client.inGameHasFocus && client.gameSettings.keyBindUseItem.getIsKeyPressed();
    }

    private void sendInput(boolean held) {
        PacketDispatcher.wrapper.sendToServer(new RestraintInputPacket(interactionPress, interactionTarget, held));
    }

    private void updateInput() {
        if(interactionPlayer == null) return;
        Minecraft client = Minecraft.getMinecraft();
        if(interactionPlayer != client.thePlayer || interactionWorld != client.theWorld || client.getNetHandler() == null) {
            sendingInput = false;
            interactionPlayer = null;
            interactionWorld = null;
            return;
        }
        boolean held = useHeld(client);
        Entity aimed = aimedEntity(client);
        if(sendingInput && (!held || aimed == null || aimed.getEntityId() != interactionTarget)) {
            sendInput(false);
            sendingInput = false;
        }
        if(!held) { interactionPlayer = null; interactionWorld = null; }
    }

    @SubscribeEvent public void useKey(InputEvent.KeyInputEvent event) { updateInput(); }
    @SubscribeEvent public void useMouse(InputEvent.MouseInputEvent event) { updateInput(); }

    public static void showProgress(Minecraft client, int press, int target, int percent) {
        progressPlayer = client.thePlayer;
        progressWorld = client.theWorld;
        progressPress = press;
        progressTarget = target;
        progressPercent = percent;
        progressUntil = Minecraft.getSystemTime() + (percent == 100 ? 500 : 650);
    }

    @SubscribeEvent public void renderInteraction(RenderGameOverlayEvent.Post event) {
        if(event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft client = Minecraft.getMinecraft();
        if(client.thePlayer == null || client.currentScreen != null || client.gameSettings.hideGUI) return;
        boolean showProgress = progressPlayer == client.thePlayer && progressWorld == client.theWorld
                && progressPress == interactionPress && progressTarget == interactionTarget && progressPercent >= 0
                && Minecraft.getSystemTime() < progressUntil && (progressPercent == 100 || sendingInput && useHeld(client));
        Entity aimed = aimedEntity(client);
        if(!showProgress && (!(aimed instanceof EntityLivingBase)
                || !Restraints.canPreviewCuffs(client.thePlayer, (EntityLivingBase) aimed))) return;

        String key = GameSettings.getKeyDisplayString(client.gameSettings.keyBindUseItem.getKeyCode());
        String label = StatCollector.translateToLocalFormatted(progressPercent == 100 && showProgress
                ? "restraint.complete" : "restraint.hold_use", key);
        int center = event.resolution.getScaledWidth() / 2;
        int top = event.resolution.getScaledHeight() / 2 + 15;
        int halfWidth = Math.max(48, client.fontRenderer.getStringWidth(label) / 2 + 6);
        Gui.drawRect(center - halfWidth, top, center + halfWidth, top + 22, 0xCC15191D);
        client.fontRenderer.drawStringWithShadow(label, center - client.fontRenderer.getStringWidth(label) / 2, top + 3, 0xFFFFFF);
        int left = center - halfWidth + 4;
        int width = halfWidth * 2 - 8;
        Gui.drawRect(left, top + 15, left + width, top + 19, 0xFF424A51);
        if(showProgress && progressPercent > 0) {
            int color = progressPercent == 100 ? 0xFF54D46A : 0xFFF0BC59;
            Gui.drawRect(left, top + 15, left + width * progressPercent / 100, top + 19, color);
        }
    }

    @SubscribeEvent public void entityTick(LivingUpdateEvent event) {
        if(!event.entity.worldObj.isRemote) return;
        EntityLivingBase entity = event.entityLiving;
        RestraintState state = RestraintState.get(entity);
        if(rigid(state)) anchored.put(entity.getEntityId(), entity);
        else anchored.remove(entity.getEntityId());
        if(!state.stunned()) return;
        if(state.stunTicks-- % 5 == 0 && entity.isEntityAlive()) {
            Minecraft mc = Minecraft.getMinecraft();
            if(mc.thePlayer == null || mc.thePlayer.getDistanceSqToEntity(entity) > 1024) return;
            java.util.Random random = entity.worldObj.rand;
            int count = 3 - mc.gameSettings.particleSetting;
            for(int i = 0; i < count; i++) {
                double x = entity.posX + (random.nextDouble() - 0.5) * entity.width;
                double y = entity.boundingBox.minY + (0.2 + 0.6 * random.nextDouble()) * entity.height;
                double z = entity.posZ + (random.nextDouble() - 0.5) * entity.width;
                mc.effectRenderer.addEffect(new ParticleSpark(entity.worldObj, x, y, z,
                        random.nextGaussian() * 0.08, 0.05, random.nextGaussian() * 0.08));
            }
        }
    }
    @SubscribeEvent public void clientTick(TickEvent.ClientTickEvent event) {
        if(event.phase != TickEvent.Phase.END) return;
        updateInput();
        Minecraft client = Minecraft.getMinecraft();
        if(progressWorld != client.theWorld || progressPlayer != client.thePlayer || Minecraft.getSystemTime() >= progressUntil) {
            progressWorld = null;
            progressPlayer = null;
        }
        if(sendingInput && --pulseDelay == 0) {
            sendInput(true);
            pulseDelay = 2;
        }
        for(Iterator<EntityLivingBase> it = anchored.values().iterator(); it.hasNext();) {
            EntityLivingBase entity = it.next(); RestraintState state = RestraintState.get(entity);
            if(entity.worldObj != client.theWorld || entity.isDead || !rigid(state)) { it.remove(); continue; }
            if(state.dimension == entity.worldObj.provider.dimensionId && entity.worldObj.blockExists(state.x, state.y, state.z)) {
                TileEntity tile = entity.worldObj.getTileEntity(state.x, state.y, state.z);
                if(tile instanceof TileEntityRestraintDevice && ((TileEntityRestraintDevice) tile).kind().isHanging()) {
                    TileEntityRestraintDevice device = (TileEntityRestraintDevice) tile;
                    net.minecraft.util.Vec3 p = device.hangingPosition(device.animationCycle(0));
                    state.anchorX = p.xCoord; state.anchorY = p.yCoord; state.anchorZ = p.zCoord;
                }
            }
            // Match the server anchor after local gravity, without changing the authoritative hitbox or AI.
            entity.ySize = 0F;
            entity.setPosition(state.anchorX, state.anchorY, state.anchorZ);
            entity.prevPosX = entity.lastTickPosX = entity.posX;
            entity.prevPosY = entity.lastTickPosY = entity.posY;
            entity.prevPosZ = entity.lastTickPosZ = entity.posZ;
            entity.motionX = entity.motionY = entity.motionZ = 0;
        }
    }
    @SubscribeEvent public void renderTick(TickEvent.RenderTickEvent event) {
        if(event.phase == TickEvent.Phase.START) renderPartial = event.renderTickTime;
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void before(RenderLivingEvent.Pre event) throws IllegalAccessException {
        RestraintState state = RestraintState.get(event.entity);
        if(state.processedByWoodchipper) {
            event.setCanceled(true);
            return;
        }
        if(!state.bound()) return;
        TileEntityRestraintDevice device = null;
        if(state.occupied() && state.dimension == event.entity.worldObj.provider.dimensionId
                && event.entity.worldObj.blockExists(state.x, state.y, state.z)) {
            TileEntity tile = event.entity.worldObj.getTileEntity(state.x, state.y, state.z);
            if(tile instanceof TileEntityRestraintDevice) device = (TileEntityRestraintDevice) tile;
            if(device instanceof TileEntityExecutionDevice && event.entity.getUniqueID().equals(device.captive)
                    && ((TileEntityExecutionDevice) device).hidesOccupant()) {
                event.setCanceled(true);
                return;
            }
        }
        ModelBase model = (ModelBase) MAIN_MODEL.get(event.renderer);
        if(device instanceof TileEntityWoodchipper) {
            TileEntityWoodchipper chipper = (TileEntityWoodchipper) device;
            WoodchipperAnimal animal = WoodchipperAnimal.of(event.entity);
            if(animal != null && chipper.holdsIntake(event.entity)) {
                animalIntake(event, model, chipper, animal);
                return;
            }
        }
        if(!(model instanceof ModelBiped) && !(model instanceof ModelVillager)) return;
        Frame frame = new Frame(); frame.entity = event.entity; frame.limb = event.entity.limbSwingAmount;
        frame.previousLimb = event.entity.prevLimbSwingAmount;
        frame.swing = event.entity.limbSwing;
        frame.held = event.entity.getHeldItem();
        if(frame.held != null) event.entity.setCurrentItemOrArmor(0, null);
        Kind kind = device == null ? null : device.kind();
        frame.chair = kind == Kind.CHAIR || kind == Kind.HEAD_CRUSHER;
        frame.wheel = kind == Kind.BREAKING_WHEEL;
        frame.cross = kind == Kind.CRUCIFIXION || frame.wheel;
        boolean flatWheel = frame.wheel && ((TileEntityExecutionDevice) device).isWheelHorizontal();
        GL11.glPushMatrix();
        if((kind != null && kind.liesFlat()) || flatWheel || state.asleep > 0 && device == null || state.stunned() && !state.device) {
            double height = kind == null ? 0.3 : kind == Kind.TABLE ? 0.38 : 0.27;
            GL11.glTranslated(event.x, event.y + height, event.z);
            GL11.glRotatef(device == null ? -event.entity.renderYawOffset : device.yaw(), 0, 1, 0);
            GL11.glRotatef(-90, 1, 0, 0);
            GL11.glTranslated(0, -event.entity.height / 2, 0);
            GL11.glRotatef(device == null ? event.entity.renderYawOffset : -device.yaw(), 0, 1, 0);
            GL11.glTranslated(-event.x, -event.y, -event.z);
        }
        if(model instanceof ModelBiped) {
            frame.model = (ModelBiped) model;
            frame.leftArm = frame.model.bipedLeftArm.showModel; frame.rightArm = frame.model.bipedRightArm.showModel;
            frame.leftLeg = frame.model.bipedLeftLeg.showModel; frame.rightLeg = frame.model.bipedRightLeg.showModel;
            if(state.jacket || state.cuffs || state.device) frame.model.bipedLeftArm.showModel = frame.model.bipedRightArm.showModel = false;
            if(frame.chair || frame.wheel) frame.model.bipedLeftLeg.showModel = frame.model.bipedRightLeg.showModel = false;
        } else if(model instanceof ModelVillager) {
            frame.villager = (ModelVillager) model;
            frame.body = frame.villager.villagerBody.showModel;
            frame.leftArm = frame.villager.villagerArms.showModel;
            frame.leftLeg = frame.villager.leftVillagerLeg.showModel; frame.rightLeg = frame.villager.rightVillagerLeg.showModel;
            if(state.jacket || frame.cross) frame.villager.villagerArms.showModel = false;
            if(frame.chair || frame.wheel) frame.villager.leftVillagerLeg.showModel = frame.villager.rightVillagerLeg.showModel = false;
        }
        if(state.device || state.incapacitated()) event.entity.limbSwingAmount = 0;
        if(event.entity instanceof EntityVillager && device instanceof TileEntityWoodchipper) {
            TileEntityWoodchipper chipper = (TileEntityWoodchipper) device;
            if(chipper.holdsIntake(event.entity)) {
                intake(event, frame, chipper);
                if(frame.villager != null && chipper.processingOccupant(event.entity)) struggle(event, chipper);
            }
        }
        frames.push(frame);
    }

    private void animalIntake(RenderLivingEvent.Pre event, ModelBase model, TileEntityWoodchipper chipper,
            WoodchipperAnimal animal) throws IllegalAccessException {
        EntityLivingBase entity = event.entity;
        Frame frame = new Frame();
        frame.entity = entity;
        frame.limb = entity.limbSwingAmount;
        frame.previousLimb = entity.prevLimbSwingAmount;
        frame.swing = entity.limbSwing;
        frame.pitch = entity.rotationPitch;
        frame.previousPitch = entity.prevRotationPitch;
        frame.hidden = new ArrayList<>();
        float depth = chipper.intakeFraction(renderPartial);
        WoodchipperModel.hide(event.renderer, model, entity, animal, depth, frame.hidden);
        GL11.glPushMatrix();
        alignIntake(event, frame, chipper);
        // The native bat model floats above its origin. Horses extend above the collision box.
        float height = entity.height;
        float feet = 0.008F;
        if(animal == WoodchipperAnimal.BAT) {
            height = 0.66F;
            feet = 0.19F;
        } else if(animal == WoodchipperAnimal.HORSE) {
            height *= 1.35F;
            int type = ((EntityHorse) entity).getHorseType();
            if(type == 1) height *= 0.87F;
            else if(type == 2) height *= 0.92F;
        } else if(entity instanceof EntityOcelot && ((EntityOcelot) entity).isTamed()) {
            height *= 0.8F;
        } else if(animal == WoodchipperAnimal.BIRD) {
            height *= 1.15F;
        }
        GL11.glTranslatef(0F, -feet - depth * height, 0F);
        float time = depth * animal.period(entity) * 4F;
        float size = WoodchipperAnimal.size(entity);
        boolean powered = chipper.processingOccupant(entity);
        float pulse = powered ? chipper.grindImpulse(renderPartial) : 0F;
        float strength = powered ? (1F - depth) * (0.65F + 0.35F * pulse) : 0F;
        float shake = MathHelper.sin(time * 1.62F) + 0.46F * MathHelper.sin(time * 2.43F);
        float sway = MathHelper.sin(time * 0.72F + MathHelper.sin(time * 0.31F));
        GL11.glTranslated(event.x, event.y, event.z);
        GL11.glRotatef(chipper.yaw(), 0, 1, 0);
        GL11.glTranslatef(0.031F * size * strength * shake, 0F, 0.018F * size * strength * sway);
        GL11.glRotatef(3.5F * strength * sway, 0, 0, 1);
        GL11.glRotatef(4F * strength * shake, 1, 0, 0);
        GL11.glRotatef(-chipper.yaw(), 0, 1, 0);
        GL11.glTranslated(-event.x, -event.y, -event.z);
        entity.prevRotationPitch = entity.rotationPitch = 9F * strength * sway;
        entity.prevLimbSwingAmount = entity.limbSwingAmount = 0.58F * strength;
        entity.limbSwing = (time * 1.85F + shake) / (entity.isChild() ? 3F : 1F);
        frames.push(frame);
    }

    private void alignIntake(RenderLivingEvent.Pre event, Frame frame, TileEntityWoodchipper chipper) {
        EntityLivingBase entity = event.entity;
        frame.intake = true;
        frame.yaw = entity.renderYawOffset;
        frame.previousYaw = entity.prevRenderYawOffset;
        frame.headYaw = entity.rotationYawHead;
        frame.previousHeadYaw = entity.prevRotationYawHead;
        entity.renderYawOffset = entity.prevRenderYawOffset = -chipper.yaw();
        entity.rotationYawHead = entity.prevRotationYawHead = -chipper.yaw();

        // Define the plane at the fixed hopper rim before moving the model and its restraint overlays.
        GL11.glPushAttrib(GL11.GL_TRANSFORM_BIT | GL11.GL_ENABLE_BIT);
        hopperPlane.clear();
        hopperPlane.put(0).put(1).put(0).put(-event.y).flip();
        GL11.glClipPlane(GL11.GL_CLIP_PLANE0, hopperPlane);
        GL11.glEnable(GL11.GL_CLIP_PLANE0);
    }

    private void intake(RenderLivingEvent.Pre event, Frame frame, TileEntityWoodchipper chipper) {
        alignIntake(event, frame, chipper);
        EntityLivingBase entity = event.entity;
        // ModelVillager spans 24 pixels below the neck and 10 above it, at RenderVillager's native scale.
        float depth = chipper.intakeFraction(renderPartial);
        float pixel = WoodchipperStage.VILLAGER_SCALE / 16F * (entity.isChild() ? WoodchipperStage.BABY_SCALE : 1F);
        // RendererLivingEntity raises the soles by 1/128 before RenderVillager scales the model.
        float soleOffset = entity.isChild() ? pixel / 8F : 0F;
        GL11.glTranslatef(0F, -pixel * WoodchipperStage.HEIGHT * depth - soleOffset, 0F);
        if(frame.villager != null) {
            if(WoodchipperStage.LEGS.reached(depth))
                frame.villager.leftVillagerLeg.showModel = frame.villager.rightVillagerLeg.showModel = false;
            frame.torsoProcessed = WoodchipperStage.TORSO.reached(depth);
            frame.armsProcessed = WoodchipperStage.ARMS.reached(depth);
            if(frame.torsoProcessed) frame.villager.villagerBody.showModel = false;
            if(frame.armsProcessed) frame.villager.villagerArms.showModel = false;
        }
    }

    private void struggle(RenderLivingEvent.Pre event, TileEntityWoodchipper chipper) {
        // Follow continuous travel across strike boundaries. Keep the body upright at the narrow rim.
        float depth = chipper.intakeFraction(renderPartial);
        boolean baby = event.entity.isChild();
        float time = depth * 4F * (baby ? WoodchipperStage.BABY_PERIOD : WoodchipperStage.ADULT_PERIOD);
        float shake = MathHelper.sin(time * 1.85F) + 0.6F * MathHelper.sin(time * 1.13F);
        float sway = MathHelper.sin(time * 0.81F + 1.7F * MathHelper.sin(time * 0.37F));
        float strength = (1F - depth) * (baby ? 0.65F : 1F);
        GL11.glTranslated(event.x, event.y, event.z);
        GL11.glRotatef(chipper.yaw(), 0, 1, 0);
        float travel = baby ? strength * WoodchipperStage.BABY_SCALE : strength;
        GL11.glTranslatef(0.027F * shake * travel, 0F, 0.018F * sway * travel);
        GL11.glRotatef(2.5F * sway * strength, 0, 0, 1);
        GL11.glRotatef(-chipper.yaw(), 0, 1, 0);
        GL11.glTranslated(-event.x, -event.y, -event.z);
        // Vanilla computes its leg angles during render. Supply a temporary kick instead of editing shared parts.
        event.entity.prevLimbSwingAmount = event.entity.limbSwingAmount = 0.35F * strength;
        // Vanilla triples the swing phase for children before computing the leg angles.
        event.entity.limbSwing = (time * 2F + shake) / (baby ? 3F : 1F);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void after(RenderLivingEvent.Post event) {
        if(frames.isEmpty() || frames.peek().entity != event.entity) return;
        Frame frame = frames.pop();
        if(frame.hidden != null) {
            for(ModelRenderer part : frame.hidden) part.showModel = true;
            event.entity.rotationPitch = frame.pitch;
            event.entity.prevRotationPitch = frame.previousPitch;
            restoreIntake(event.entity, frame);
            return;
        }
        RestraintState s = RestraintState.get(event.entity);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(event.x, event.y, event.z); GL11.glRotatef(-event.entity.renderYawOffset, 0, 1, 0);
        float scale = event.entity.height / 1.8F;
        GL11.glScalef(scale, scale, scale);
        Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE);
        GL11.glColor4f(1, 1, 1, 1);
        if(s.jacket && !frame.torsoProcessed) jacket.render(0.0625F);
        if(frame.cross) outstretchedArms.render(0.0625F);
        else if(!frame.armsProcessed) {
            if(frame.model != null && (s.cuffs || s.jacket || s.device) || frame.villager != null && s.jacket) sleeves.render(0.0625F);
            if(s.cuffs) cuffs.render(0.0625F);
        }
        if(frame.chair) seatedLegs.render(0.0625F);
        if(frame.wheel) spreadLegs.render(0.0625F);
        GL11.glPopMatrix(); GL11.glPopAttrib();
        if(frame.model != null) {
            frame.model.bipedLeftArm.showModel = frame.leftArm; frame.model.bipedRightArm.showModel = frame.rightArm;
            frame.model.bipedLeftLeg.showModel = frame.leftLeg; frame.model.bipedRightLeg.showModel = frame.rightLeg;
        }
        if(frame.villager != null) {
            frame.villager.villagerBody.showModel = frame.body;
            frame.villager.villagerArms.showModel = frame.leftArm;
            frame.villager.leftVillagerLeg.showModel = frame.leftLeg; frame.villager.rightVillagerLeg.showModel = frame.rightLeg;
        }
        if(frame.held != null) event.entity.setCurrentItemOrArmor(0, frame.held);
        restoreIntake(event.entity, frame);
    }

    private void restoreIntake(EntityLivingBase entity, Frame frame) {
        entity.limbSwingAmount = frame.limb;
        entity.prevLimbSwingAmount = frame.previousLimb;
        entity.limbSwing = frame.swing;
        if(frame.intake) {
            entity.renderYawOffset = frame.yaw;
            entity.prevRenderYawOffset = frame.previousYaw;
            entity.rotationYawHead = frame.headYaw;
            entity.prevRotationYawHead = frame.previousHeadYaw;
            GL11.glPopAttrib();
        }
        GL11.glPopMatrix();
    }
}
