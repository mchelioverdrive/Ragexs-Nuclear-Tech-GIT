package com.hbm.handler.restraint;

import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.Iterator;
import java.util.WeakHashMap;
import com.hbm.config.RestraintConfig;
import com.hbm.config.RestraintConfig.TaserValues;
import com.hbm.config.WoodchipperConfig;
import com.hbm.entity.mob.EntityCyberCrab;
import com.hbm.entity.mob.EntityUAP;
import com.hbm.entity.mob.EntityUFO;
import com.hbm.entity.mob.EntityUFOBase;
import com.hbm.entity.mob.botprime.EntityBOTPrimeBase;
import com.hbm.entity.mob.gemini.EntityFakePerson;
import com.hbm.handler.GeminiCaptures;
import com.hbm.items.ModItems;
import com.hbm.items.weapon.ItemTaser;
import com.hbm.packet.PacketDispatcher;
import com.hbm.packet.toclient.RestraintPacket;
import com.hbm.packet.toclient.RestraintProgressPacket;
import com.hbm.packet.toserver.RestraintInputPacket;
import com.hbm.tileentity.machine.TileEntityRestraintDevice;
import com.hbm.tileentity.machine.TileEntityWoodchipper;
import com.hbm.util.ArmorUtil;
import cpw.mods.fml.common.eventhandler.Event.Result;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.C03PacketPlayer;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.EntityEvent.EntityConstructing;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;

/** All mutations and damage run on the owning server tick or native interaction callback. */
public final class Restraints {
    private static final UUID SPEED = UUID.fromString("14f1512a-bf1c-4dfe-909c-c77679e7e7c1");
    private static final UUID RECOVERY_WEAKNESS = UUID.fromString("d91e9e58-233a-4516-a830-0668d23a8d94");
    private static final int INPUT_TIMEOUT = 12;
    private final Map<World, Map<Integer, UUID>> anchors = new WeakHashMap<World, Map<Integer, UUID>>();
    public static final DamageSource INJECTION = new DamageSource("rntInjection").setDamageBypassesArmor();
    public static final DamageSource BLADE = new DamageSource("rntBlade").setDamageBypassesArmor();
    public static final DamageSource ELECTRIC = new DamageSource("rntElectric").setDamageBypassesArmor();
    public static final DamageSource HANGING = new DamageSource("rntHanging").setDamageBypassesArmor().setDamageIsAbsolute();
    public static final DamageSource RIB_HANGING = new DamageSource("rntRibHanging").setDamageBypassesArmor();

    public static boolean compatible(EntityLivingBase e) {
        return compatible(e, false);
    }

    public static boolean compatible(EntityLivingBase e, boolean allowBosses) {
        return compatible(e, allowBosses, false);
    }

    public static boolean compatibleWithWoodchipper(EntityLivingBase e, boolean allowBosses) {
        return compatible(e, allowBosses, true);
    }

    private static boolean compatible(EntityLivingBase e, boolean allowBosses, boolean woodchipper) {
        boolean babyVillager = woodchipper && e instanceof EntityVillager && e.isChild();
        if(!RestraintConfig.enabled || !e.isEntityAlive() || !allowBosses && e instanceof IBossDisplayData) return false;
        String name = EntityList.getEntityString(e);
        if(RestraintConfig.excluded.contains(name)) return false;
        if(woodchipper && WoodchipperAnimal.of(e) != null)
            return e.width > 0F && e.width <= 1.5F && e.height > 0F && e.height <= 2.5F;
        if(e.width > 0.95F || e.height > 2.5F
                || !babyVillager && (e.width < 0.35F || e.height < 1.3F)) return false;
        if(e instanceof EntityPlayer) return RestraintConfig.players;
        return e instanceof IBossDisplayData || e instanceof EntityVillager || e instanceof EntityZombie || e instanceof EntitySkeleton
                || RestraintConfig.humanoids.contains(name)
                || e instanceof EntityCreature && !(e instanceof EntityCreeper) && !(e instanceof EntityBlaze) && e.height / e.width >= 2.4F;
    }

    private static boolean legacyEnabled(EntityLivingBase e) {
        return RestraintConfig.enabled && (!(e instanceof EntityPlayer) || RestraintConfig.players);
    }

    private static boolean canStun(EntityPlayer player, EntityLivingBase target, TaserValues settings) {
        if(target == player || target.worldObj != player.worldObj || !target.isEntityAlive()
                || target.isEntityInvulnerable() || !target.canAttackWithItem() || !GeminiCaptures.available(target)
                || target.ridingEntity != null || target.riddenByEntity != null || target instanceof EntityHorse
                || target instanceof EntityPig && ((EntityPig) target).getSaddled()
                || target instanceof EntityCyberCrab || target instanceof EntityBOTPrimeBase || target instanceof EntityIronGolem
                || target instanceof EntityUFO || target instanceof EntityUFOBase || target instanceof EntityUAP
                || RestraintConfig.excluded.contains(EntityList.getEntityString(target))) return false;
        if(target instanceof EntityPlayer) {
            EntityPlayer other = (EntityPlayer) target;
            return settings.players && !other.capabilities.disableDamage && !other.isPlayerSleeping()
                    && other.canAttackPlayer(player) && !ArmorUtil.checkForFaraday(other);
        }
        // The vanilla Wither uses the normal AI entry point. Other bosses can own movement outside it.
        if(target instanceof IBossDisplayData && !(settings.bosses && target.getClass() == EntityWither.class
                && ((EntityWither) target).func_82212_n() == 0)) return false;
        return target instanceof EntityLiving && (target instanceof IMob ? settings.hostile : settings.passive);
    }

    private static boolean taserReady(EntityPlayer player, EntityLivingBase target, ItemStack held, boolean feedback) {
        TaserValues settings = RestraintConfig.taser;
        RestraintState victim = RestraintState.get(target);
        RestraintState user = RestraintState.get(player);
        long now = MinecraftServer.getServer().worldServerForDimension(0).getTotalWorldTime();
        String failure = null;
        if(!settings.enabled) failure = "item.taser.disabled";
        else if(!canStun(player, target, settings)) failure = "item.taser.invalid_target";
        else if(victim.incapacitated() || victim.onset > 0 || victim.device) failure = "item.taser.target_unavailable";
        else if(now < user.nextTaserUse) failure = "item.taser.cooldown";
        else if(((ItemTaser) held.getItem()).getStoredEnergyQuanta(held) < ItemTaser.DISCHARGE_QUANTA)
            failure = "item.taser.empty";
        if(failure != null && feedback) message(player, failure);
        return failure == null;
    }

    private static boolean useTaser(EntityPlayer player, EntityLivingBase target, ItemStack held) {
        TaserValues settings = RestraintConfig.taser;
        RestraintState victim = RestraintState.get(target);
        RestraintState user = RestraintState.get(player);
        long now = MinecraftServer.getServer().worldServerForDimension(0).getTotalWorldTime();
        DamageSource discharge = new EntityDamageSource("electricity", player).setDamageBypassesArmor();
        if(settings.damage > 0 ? !target.attackEntityFrom(discharge, settings.damage) : ForgeHooks.onLivingAttack(target, discharge, 0)) {
            message(player, "item.taser.discharge_rejected");
            return false;
        }

        user.nextTaserUse = now + settings.cooldown;
        ((ItemTaser) held.getItem()).extractEnergyQuanta(held, ItemTaser.DISCHARGE_QUANTA);
        player.inventory.markDirty();
        player.openContainer.detectAndSendChanges();
        target.worldObj.playSoundAtEntity(target, "hbm:weapon.sparkShoot", 0.6F, 1.1F);
        if(!target.isEntityAlive()) return true;
        victim.stunTicks = settings.duration;
        target.setSprinting(false);
        if(target instanceof EntityLiving) ((EntityLiving) target).getNavigator().clearPathEntity();
        if(target instanceof EntityWither) {
            // Wither flight reads the watched targets before it enters native living travel.
            EntityWither wither = (EntityWither) target;
            for(int head = 0; head < 3; head++) wither.func_82211_c(head, 0);
        }
        if(target instanceof EntityPlayerMP) {
            EntityPlayerMP stunned = (EntityPlayerMP) target;
            stunned.setSneaking(false);
            stunned.clearItemInUse();
            stunned.theItemInWorldManager.cancelDestroyingBlock(0, 0, 0);
            if(stunned.openContainer != stunned.inventoryContainer) stunned.closeScreen();
        }
        changed(target);
        return true;
    }

    /** Hook inside native living travel. Both AI modes and the jump branch are skipped, while physics still runs. */
    public static boolean stunBlocksMovement(Object entity) {
        EntityLivingBase living = (EntityLivingBase) entity;
        RestraintState state = RestraintState.get(living);
        if(state.stunned()) return true;
        // Clearing scheduled tasks alone leaves legacy AI and custom flight controllers running.
        if(!state.occupied() || living instanceof EntityPlayer || state.dimension != living.worldObj.provider.dimensionId
                || !living.worldObj.blockExists(state.x, state.y, state.z)) return false;
        TileEntity tile = living.worldObj.getTileEntity(state.x, state.y, state.z);
        if(!(tile instanceof TileEntityWoodchipper)) return false;
        TileEntityWoodchipper chipper = (TileEntityWoodchipper) tile;
        return living.worldObj.isRemote ? chipper.holdsIntake(living) : chipper.owns(living);
    }

    /** C03 supplies absolute positions. During a stun only take the player's look from the packet. */
    public static boolean handleStunnedPosition(Object handler, Object message) {
        EntityPlayerMP player = ((NetHandlerPlayServer) handler).playerEntity;
        RestraintState s = RestraintState.get(player);
        if(!s.stunned() || player.playerConqueredTheEnd) return false;
        C03PacketPlayer packet = (C03PacketPlayer) message;
        if(packet.func_149463_k() && Float.isFinite(packet.func_149462_g()) && Float.isFinite(packet.func_149470_h())) {
            player.rotationYaw = packet.func_149462_g();
            player.rotationPitch = packet.func_149470_h();
        }
        if(packet.func_149466_j() && !(player.getDistanceSq(packet.func_149464_c(), packet.func_149467_d(), packet.func_149472_e()) <= 0.0625D))
            s.correctStunPosition = true;
        return true;
    }

    /** The connection ticks once on the server after packet dispatch, regardless of C03 frequency. */
    public static void tickStunnedPlayer(Object handler) {
        EntityPlayerMP player = ((NetHandlerPlayServer) handler).playerEntity;
        RestraintState s = RestraintState.get(player);
        if(!s.stunned() || !player.isEntityAlive() || player.playerConqueredTheEnd) return;
        World world = player.worldObj;
        double oldY = player.posY;
        player.onUpdateEntity();
        if(!s.stunned() || !player.isEntityAlive() || player.worldObj != world) return;
        if(!s.device) player.handleFalling(player.posY - oldY, player.onGround);
        if(!s.stunned() || !player.isEntityAlive()) return;
        MinecraftServer.getServer().getConfigurationManager().updatePlayerPertinentChunks(player);
        if(--s.stunTicks == 0 || s.correctStunPosition) {
            s.correctStunPosition = false;
            player.setPositionAndUpdate(player.posX, player.posY, player.posZ);
            if(player.motionX != 0 || player.motionY != 0 || player.motionZ != 0)
                player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(player));
        }
        if(!s.stunned()) changed(player);
    }

    public static boolean stunnedPlayerInteraction(Object handler) {
        return RestraintState.get(((NetHandlerPlayServer) handler).playerEntity).stunned();
    }

    public static boolean sedate(EntityLivingBase e) {
        if(e.worldObj.isRemote || !compatible(e)) return false;
        RestraintState s = RestraintState.get(e);
        if(!canSedate(s)) return false;
        s.onset = RestraintConfig.onsetTicks;
        s.asleep = 0;
        changed(e);
        return true;
    }

    private static boolean canSedate(RestraintState state) {
        return !state.stunned() && state.onset == 0 && state.asleep == 0 && state.recovery == 0;
    }

    public static void changed(EntityLivingBase e) {
        if(e.worldObj.isRemote) return;
        RestraintState s = RestraintState.get(e);
        s.controlAI(e, legacyEnabled(e) && s.legacyBound());
        updateModifiers(e, s);
        ((net.minecraft.world.WorldServer) e.worldObj).getEntityTracker().func_151247_a(e, PacketDispatcher.wrapper.getPacketFrom(new RestraintPacket(e)));
        if(e instanceof EntityPlayerMP) PacketDispatcher.wrapper.sendTo(new RestraintPacket(e), (EntityPlayerMP) e);
    }

    /** One saved, server-owned timer for both table and confirmed self-use. */
    public static boolean inject(EntityLivingBase e) {
        return inject(e, null);
    }

    public static boolean inject(EntityLivingBase e, UUID operator) {
        if(e.worldObj.isRemote || !compatible(e)) return false;
        RestraintState s = RestraintState.get(e);
        if(s.terminal > 0) return false;
        s.terminal = RestraintConfig.injectionTicks;
        s.terminalElapsed = 0;
        s.injectionOperator = operator;
        changed(e);
        return true;
    }

    private static void updateModifiers(EntityLivingBase e, RestraintState s) {
        boolean enabled = legacyEnabled(e);
        // Stop voluntary travel without cancelling collision impulses, gravity or native forced movement.
        double amount = s.stunned() || enabled && s.legacyBound() ? -1 : !enabled ? 0 : s.onset > 0 ? -0.75 : s.recovery > 0 ? -0.5 : 0;
        updateModifier(e.getEntityAttribute(SharedMonsterAttributes.movementSpeed), SPEED, "RNT restraint slowing", amount);
        // An independent modifier avoids replacing or removing weakness from other gameplay sources.
        updateModifier(e.getEntityAttribute(SharedMonsterAttributes.attackDamage), RECOVERY_WEAKNESS,
                "RNT ketamine recovery weakness", enabled && s.recovery > 0 ? -0.5 : 0);
    }

    private static void updateModifier(IAttributeInstance attribute, UUID id, String name, double amount) {
        if(attribute == null) return;
        AttributeModifier previous = attribute.getModifier(id);
        if(previous != null && previous.getAmount() == amount) return;
        if(previous != null) attribute.removeModifier(previous);
        if(amount != 0) attribute.applyModifier(new AttributeModifier(id, name, amount, 2).setSaved(false));
    }

    @SubscribeEvent public void construct(EntityConstructing event) {
        if(event.entity instanceof EntityLivingBase) RestraintState.get((EntityLivingBase) event.entity);
    }

    @SubscribeEvent public void tracking(net.minecraftforge.event.entity.player.PlayerEvent.StartTracking event) {
        if(event.target instanceof EntityLivingBase && event.entityPlayer instanceof EntityPlayerMP)
            PacketDispatcher.wrapper.sendTo(new RestraintPacket((EntityLivingBase) event.target), (EntityPlayerMP) event.entityPlayer);
    }

    /** Catch a hard landing before native fall damage can kill a mob on the hopper rim. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void woodchipperLanding(LivingFallEvent event) {
        if(captureLanding(event.entityLiving)) event.setCanceled(true);
    }

    private static boolean captureLanding(EntityLivingBase e) {
        if(e.worldObj.isRemote || e instanceof EntityPlayer || !TileEntityWoodchipper.entitiesEnabled()
                || !compatibleWithWoodchipper(e, WoodchipperConfig.settings.bosses) || RestraintState.get(e).occupied()) return false;
        int y = MathHelper.floor_double(e.boundingBox.minY - 0.001D);
        // The entity center can be outside the block while its hitbox rests on the rim.
        for(int x = MathHelper.floor_double(e.boundingBox.minX); x <= MathHelper.floor_double(e.boundingBox.maxX); x++) {
            for(int z = MathHelper.floor_double(e.boundingBox.minZ); z <= MathHelper.floor_double(e.boundingBox.maxZ); z++) {
                if(!e.worldObj.blockExists(x, y, z)) continue;
                TileEntity tile = e.worldObj.getTileEntity(x, y, z);
                if(tile instanceof TileEntityWoodchipper && ((TileEntityWoodchipper) tile).tryAutomaticIntake(e)) return true;
            }
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void tick(LivingUpdateEvent event) {
        EntityLivingBase e = event.entityLiving;
        if(e.worldObj.isRemote || !e.isEntityAlive()) return;
        RestraintState s = RestraintState.get(e);
        if(!s.active() && s.escort == null) return;
        boolean sync = e.ticksExisted % 20 == 0;
        if(!legacyEnabled(e) && (s.legacyActive() || s.escort != null)) {
            if(s.cuffs) e.entityDropItem(new ItemStack(ModItems.handcuffs), 0);
            if(s.jacket) e.entityDropItem(new ItemStack(ModItems.straight_jacket), 0);
            clearLegacy(s);
            sync = true;
        }
        if(!(e instanceof EntityPlayerMP) && s.stunned() && --s.stunTicks == 0) sync = true;
        if(s.recovery > 0 && --s.recovery == 0) sync = true;
        if(s.onset > 0 && --s.onset == 0) {
            s.asleep = RestraintConfig.sedationTicks;
            s.anchored = false; sync = true;
        } else if(s.asleep > 0 && --s.asleep == 0) {
            s.recovery = RestraintConfig.recoveryTicks;
            s.anchored = false; sync = true;
        }
        if(s.terminal > 0) {
            --s.terminal; ++s.terminalElapsed;
            if(s.terminalElapsed % 20 == 0 && RestraintConfig.injectionDamage > 0)
                ExecutionCredit.hit(e, INJECTION, RestraintConfig.injectionDamage, s.injectionOperator);
            if(s.terminal == 0) { s.injectionOperator = null; sync = true; }
        }
        if(!e.isEntityAlive()) return;
        if(s.occupied()) {
            if(s.dimension != e.worldObj.provider.dimensionId) clearDevice(e);
            else if(e.worldObj.blockExists(s.x, s.y, s.z)) {
                TileEntity tile = e.worldObj.getTileEntity(s.x, s.y, s.z);
                if(!(tile instanceof TileEntityRestraintDevice) || !((TileEntityRestraintDevice) tile).owns(e)) clearDevice(e);
                else ((TileEntityRestraintDevice) tile).position(e);
            } else {
                // Never force-load the device chunk; hold at the last saved anchor until it returns.
                hold(e, s);
            }
        }
        s.controlAI(e, s.legacyBound());
        updateModifiers(e, s);
        EntityPlayer leader = escort(e, s);
        if(s.escort != null && leader == null) { s.escort = null; sync = true; }
        if(!s.device) s.anchored = false;
        if(s.bound()) {
            e.setJumping(false); e.moveForward = e.moveStrafing = 0;
            if(e instanceof EntityLiving) ((EntityLiving) e).getNavigator().clearPathEntity();
        }
        if(s.device || leader != null) {
            Map<Integer, UUID> worldAnchors = anchors.get(e.worldObj);
            if(worldAnchors == null) { worldAnchors = new HashMap<Integer, UUID>(); anchors.put(e.worldObj, worldAnchors); }
            worldAnchors.put(e.getEntityId(), e.getUniqueID());
        }
        if(sync) changed(e);
    }

    private static boolean fakePersonBody(EntityLivingBase e) {
        return e instanceof EntityFakePerson && ((EntityFakePerson) e).isRecovering();
    }

    private static boolean dragTarget(EntityLivingBase e, RestraintState s) {
        return legacyEnabled(e) && (s.bound() || fakePersonBody(e));
    }

    private static EntityPlayer escort(EntityLivingBase e, RestraintState s) {
        EntityPlayer leader = s.escort == null || s.device || !dragTarget(e, s) || e.ridingEntity != null || e.riddenByEntity != null
                ? null : e.worldObj.func_152378_a(s.escort);
        return leader != null && leader != e && leader.worldObj == e.worldObj && leader.isEntityAlive()
                && e.worldObj.playerEntities.contains(leader) && !blocked(leader)
                && leader.getDistanceSqToEntity(e) < 100 ? leader : null;
    }

    /** Apply device anchors or collision-aware dragging after native physics. */
    @SubscribeEvent public void endTick(TickEvent.WorldTickEvent event) {
        if(event.phase != TickEvent.Phase.END || event.world.isRemote) return;
        Map<Integer, UUID> entries = anchors.get(event.world);
        if(entries == null) return;
        for(Iterator<Map.Entry<Integer, UUID>> it = entries.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Integer, UUID> entry = it.next();
            Entity entity = event.world.getEntityByID(entry.getKey());
            if(!(entity instanceof EntityLivingBase) || !entity.getUniqueID().equals(entry.getValue()) || !entity.isEntityAlive()) { it.remove(); continue; }
            EntityLivingBase e = (EntityLivingBase) entity;
            RestraintState s = RestraintState.get(e);
            if(!RestraintConfig.enabled) { it.remove(); continue; }
            if(s.device) {
                hold(e, s);
                e.motionX = e.motionY = e.motionZ = 0; e.fallDistance = 0;
            } else {
                EntityPlayer leader = escort(e, s);
                if(leader == null) {
                    if(s.escort != null) { s.escort = null; changed(e); }
                    it.remove(); continue;
                }
                double dx = leader.posX - e.posX, dz = leader.posZ - e.posZ;
                double distance = Math.sqrt(dx * dx + dz * dz);
                if(distance > 1.6) {
                    double step = Math.min(0.32, (distance - 1.6) * 0.25);
                    boolean grounded = e.onGround;
                    // moveEntity preserves native stepping, walls, collision and gravity. Never teleport through obstructions.
                    e.moveEntity(dx / distance * step, 0, dz / distance * step);
                    if(grounded && e.isCollidedHorizontally && leader.posY > e.posY + 0.5) e.motionY = 0.42;
                    // A player's own client is excluded from ordinary tracker position packets.
                    if(e instanceof EntityPlayerMP && ((EntityPlayerMP) e).playerNetServerHandler != null)
                        e.setPositionAndUpdate(e.posX, e.posY, e.posZ);
                    e.velocityChanged = true;
                }
            }
        }
    }
    @SubscribeEvent public void unload(net.minecraftforge.event.world.WorldEvent.Unload event) { anchors.remove(event.world); }

    private static void releaseOwned(EntityPlayer player, World world) {
        if(world == null || world.isRemote) return;
        for(Object entry : world.loadedEntityList) if(entry instanceof EntityLivingBase) {
            EntityLivingBase e = (EntityLivingBase) entry;
            RestraintState s = RestraintState.get(e);
            if(player.getUniqueID().equals(s.escort)) { s.escort = null; s.anchored = false; changed(e); }
        }
    }
    @SubscribeEvent public void logout(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent event) {
        RestraintState state = RestraintState.get(event.player);
        state.interaction = null;
        state.stunTicks = 0;
        releaseOwned(event.player, event.player.worldObj);
    }
    @SubscribeEvent public void dimension(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent event) {
        cancelInteraction(event.player);
        RestraintState state = RestraintState.get(event.player);
        state.interactionInput = null;
        if(state.stunned()) {
            state.stunTicks = 0;
            state.correctStunPosition = false;
            changed(event.player);
        }
        releaseOwned(event.player, net.minecraftforge.common.DimensionManager.getWorld(event.fromDim));
    }

    private static void hold(EntityLivingBase e, RestraintState s) {
        if(!s.anchored) { s.anchorX = e.posX; s.anchorY = e.posY; s.anchorZ = e.posZ; s.anchored = true; }
        e.setPosition(s.anchorX, s.anchorY, s.anchorZ);
    }

    public static boolean blocked(EntityLivingBase e) {
        RestraintState s = RestraintState.get(e);
        return s.stunned() || (e.worldObj.isRemote || legacyEnabled(e)) && s.legacyBound();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST) public void attack(LivingAttackEvent event) {
        // Some mobs apply fall damage directly without posting LivingFallEvent.
        if(event.source == DamageSource.fall && captureLanding(event.entityLiving)) {
            event.setCanceled(true);
            return;
        }
        Entity source = event.source.getEntity();
        if(source instanceof EntityLivingBase && blocked((EntityLivingBase) source)) event.setCanceled(true);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public void playerAttack(AttackEntityEvent event) {
        if(blocked(event.entityPlayer)) event.setCanceled(true);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public void itemUse(PlayerUseItemEvent.Start event) {
        if(blocked(event.entityPlayer)) event.setCanceled(true);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public void blockUse(PlayerInteractEvent event) {
        if(blocked(event.entityPlayer)) event.setCanceled(true);
    }

    public static boolean isApplicationTool(ItemStack held) {
        return held != null && (held.getItem() == ModItems.handcuffs || held.getItem() == ModItems.straight_jacket
                || held.getItem() == ModItems.tranquilizer_syringe || held.getItem() == ModItems.taser);
    }

    // Woodchipper-only captives can be cuffed and escorted without widening other devices' eligibility.
    private static boolean canHandle(EntityLivingBase target, ItemStack held) {
        return compatible(target) || (target instanceof EntityVillager && target.isChild() || WoodchipperAnimal.of(target) != null)
                && (held == null || held.getItem() == Items.lead || held.getItem() == ModItems.handcuffs)
                && TileEntityWoodchipper.entitiesEnabled() && compatibleWithWoodchipper(target, false);
    }

    public static boolean handlesEntityUse(EntityLivingBase target, ItemStack held) {
        if(isApplicationTool(held)) return held.getItem() == ModItems.taser || canHandle(target, held);
        return (held == null || held.getItem() == Items.lead) && dragTarget(target, RestraintState.get(target));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST) public void woodchipperLeadUse(PlayerInteractEvent event) {
        EntityPlayer player = event.entityPlayer;
        ItemStack held = player.getHeldItem();
        if(event.world.isRemote || event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK
                || event.useBlock == Result.DENY
                || !player.isSneaking() || held == null || held.getItem() != Items.lead) return;
        // Forge skips block activation while sneaking with a vanilla lead.
        TileEntity tile = event.world.getTileEntity(event.x, event.y, event.z);
        if(tile instanceof TileEntityWoodchipper && ((TileEntityWoodchipper) tile).interact(player)) event.setCanceled(true);
    }

    public static boolean canPreviewCuffs(EntityPlayer player, EntityLivingBase target) {

        ItemStack held = player.getHeldItem();
        return held != null && held.getItem() == ModItems.handcuffs && inReach(player, target)
                && chooseAction(player, target, held, false) == Action.CUFF;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST) public void interact(EntityInteractEvent event) {
        EntityPlayer player = event.entityPlayer;
        if(blocked(player)) { event.setCanceled(true); return; }
        if(!(event.target instanceof EntityLivingBase)) return;
        EntityLivingBase e = (EntityLivingBase) event.target;
        ItemStack held = player.getHeldItem();
        if(!handlesEntityUse(e, held)) return;
        event.setCanceled(true);
        beginInteraction(player, e, held);
    }

    private enum Action {
        CUFF, JACKET, SEDATE, STUN, REMOVE_CUFFS, REMOVE_JACKET, GRAB, RELEASE
    }

    static final class Interaction {
        final EntityLivingBase target;
        final ItemStack held;
        final int slot, duration;
        Action action;
        final long requestedAt;
        int press;
        long startedAt;

        Interaction(EntityPlayer player, EntityLivingBase target, ItemStack held) {
            this.target = target;
            this.held = held;
            slot = player.inventory.currentItem;
            duration = RestraintConfig.interactionTicks;
            requestedAt = player.worldObj.getTotalWorldTime();
        }
    }

    private static boolean inReach(EntityPlayer player, EntityLivingBase target) {
        return player.isEntityAlive() && target.isEntityAlive() && !player.isUsingItem() && !blocked(player)
                && target.worldObj == player.worldObj && player.worldObj.getEntityByID(target.getEntityId()) == target
                && player.getDistanceSqToEntity(target) < 36 && player.canEntityBeSeen(target);
    }

    private static Action chooseAction(EntityPlayer player, EntityLivingBase e, ItemStack held, boolean feedback) {
        if(held != null && held.stackSize <= 0) return null;
        if(held != null && held.getItem() == ModItems.taser)
            return taserReady(player, e, held, feedback) ? Action.STUN : null;

        RestraintState s = RestraintState.get(e);
        boolean draggable = dragTarget(e, s);
        // Fallen child disguises can be dragged without widening live restraint/sedation eligibility.
        boolean bodyDrag = fakePersonBody(e) && !player.isSneaking() && (held == null || held.getItem() == Items.lead)
                && RestraintConfig.enabled && !RestraintConfig.excluded.contains(EntityList.getEntityString(e));
        boolean stunDrag = s.stunned() && draggable && !player.isSneaking() && (held == null || held.getItem() == Items.lead);
        if(!canHandle(e, held) && !bodyDrag && !stunDrag) return null;
        if(s.occupied()) {
            if(feedback) message(player, "restraint.in_device");
            return null;
        }
        EntityPlayer owner = escort(e, s);
        if(owner != null && owner != player) {
            if(feedback) message(player, "restraint.escort_busy");
            return null;
        }
        if((held == null || held.getItem() == Items.lead) && !player.isSneaking() && draggable)
            return owner == player ? Action.RELEASE : Action.GRAB;
        if(held == null && player.isSneaking())
            return s.jacket ? Action.REMOVE_JACKET : s.cuffs ? Action.REMOVE_CUFFS : null;
        if(held == null) return null;
        if(held.getItem() == ModItems.handcuffs || held.getItem() == ModItems.straight_jacket) {
            // Incapacitation can coexist with equipment. An external grip or device still owns its captive.
            if(!GeminiCaptures.available(e)) return null;
            if(held.getItem() == ModItems.handcuffs) return s.cuffs ? null : Action.CUFF;
            return !s.jacket && (s.cuffs || s.incapacitated()) ? Action.JACKET : null;
        }
        if(!player.isSneaking() && held.getItem() == ModItems.tranquilizer_syringe && canSedate(s))
            return Action.SEDATE;
        return null;
    }

    private static void beginInteraction(EntityPlayer player, EntityLivingBase target, ItemStack held) {
        if(player.worldObj.isRemote || !(player instanceof EntityPlayerMP) || !inReach(player, target)) return;
        RestraintState state = RestraintState.get(player);
        RestraintInputPacket input = state.interactionInput;
        Interaction previous = state.interaction;
        if(previous != null) {
            if(previous.press == 0 && previous.target == target && previous.held == held) return;
            if(previous.press != 0 && input != null && input.press() == previous.press && input.holds(previous.target.getEntityId())) return;
            cancelInteraction(player);
        }
        state.interaction = new Interaction(player, target, held);
    }

    public static void offerInput(EntityPlayerMP player, RestraintInputPacket input) {
        // The state was attached when the player was constructed. Do not create state on Netty's thread.
        RestraintState state = (RestraintState) player.getExtendedProperties(RestraintState.KEY);
        if(state != null) state.interactionInput = input;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void tickInteractions(TickEvent.WorldTickEvent event) {
        if(event.phase != TickEvent.Phase.END || event.world.isRemote) return;
        for(Object entity : event.world.playerEntities)
            if(entity instanceof EntityPlayerMP) tickInteraction((EntityPlayerMP) entity);
    }

    private static void tickInteraction(EntityPlayerMP player) {
        RestraintState state = RestraintState.get(player);
        RestraintInputPacket input = state.interactionInput;
        long now = player.worldObj.getTotalWorldTime();
        boolean freshInput = input != state.sampledInteractionInput;
        if(freshInput) {
            state.sampledInteractionInput = input;
            state.interactionInputAt = now;
        }
        Interaction interaction = state.interaction;
        if(interaction == null) return;
        boolean holding = input != null && input.holds(interaction.target.getEntityId())
                && now - state.interactionInputAt < INPUT_TIMEOUT;
        if(!inReach(player, interaction.target) || player.inventory.currentItem != interaction.slot
                || player.getHeldItem() != interaction.held) {
            cancelInteraction(player);
            return;
        }
        if(interaction.press == 0) {
            if(now - interaction.requestedAt >= INPUT_TIMEOUT) cancelInteraction(player);
            else if(holding && input.press() != state.usedInteractionPress) {
                interaction.press = state.usedInteractionPress = input.press();
                interaction.action = chooseAction(player, interaction.target, interaction.held, true);
                if(interaction.action == null) {
                    state.interaction = null;
                    return;
                }
                interaction.startedAt = now;
                showProgress(player, interaction, 0);
            }
            return;
        }
        if(!holding || input.press() != interaction.press
                || chooseAction(player, interaction.target, interaction.held, interaction.action == Action.STUN) != interaction.action) {
            cancelInteraction(player);
            return;
        }
        long elapsed = now - interaction.startedAt;
        // Require a new held sample at completion so a gap in input cannot finish an action.
        if(elapsed >= interaction.duration && freshInput) {
            state.interaction = null;
            showProgress(player, interaction, completeInteraction(player, interaction) ? 100 : -1);
        } else if(elapsed % 2 == 0) {
            showProgress(player, interaction, (int) Math.min(99, elapsed * 100 / interaction.duration));
        }
    }

    private static void showProgress(EntityPlayerMP player, Interaction interaction, int percent) {
        PacketDispatcher.wrapper.sendTo(new RestraintProgressPacket(interaction.press, interaction.target.getEntityId(), percent), player);
    }

    private static void cancelInteraction(EntityPlayer player) {
        RestraintState state = RestraintState.get(player);
        if(state.interaction == null) return;
        if(state.interaction.press != 0 && player instanceof EntityPlayerMP)
            showProgress((EntityPlayerMP) player, state.interaction, -1);
        state.interaction = null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void interruptOnHurt(LivingHurtEvent event) {
        if(event.ammount > 0 && event.entityLiving instanceof EntityPlayerMP)
            cancelInteraction((EntityPlayerMP) event.entityLiving);
    }

    private static boolean completeInteraction(EntityPlayer player, Interaction interaction) {
        EntityLivingBase e = interaction.target;
        ItemStack held = interaction.held;
        RestraintState s = RestraintState.get(e);
        switch(interaction.action) {
        case GRAB:
        case RELEASE:
            s.escort = interaction.action == Action.GRAB ? player.getUniqueID() : null;
            s.anchored = false;
            changed(e);
            message(player, s.escort == null ? "restraint.escort_stop" : "restraint.escort");
            break;
        case REMOVE_JACKET:
            s.jacket = false;
            give(player, new ItemStack(ModItems.straight_jacket));
            s.anchored = false;
            if(!s.bound()) s.escort = null;
            changed(e);
            break;
        case REMOVE_CUFFS:
            s.cuffs = false;
            s.escort = null;
            s.anchored = false;
            give(player, new ItemStack(ModItems.handcuffs));
            changed(e);
            break;
        case CUFF:
            s.cuffs = true;
            s.anchored = false;
            consume(player, held);
            changed(e);
            break;
        case JACKET:
            s.jacket = true;
            consume(player, held);
            changed(e);
            break;
        case SEDATE:
            if(!sedate(e)) return false;
            consume(player, held);
            give(player, new ItemStack(ModItems.syringe_empty));
            e.worldObj.playSoundAtEntity(e, "random.fizz", 0.4F, 1.5F);
            break;
        case STUN:
            return useTaser(player, e, held);
        }
        return true;
    }

    public static void consume(EntityPlayer p, ItemStack stack) {
        // Restraints represent physical inventory even in creative; removal always returns exactly one.
        --stack.stackSize;
        if(stack.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
        p.inventory.markDirty(); p.inventoryContainer.detectAndSendChanges();
    }
    public static void give(EntityPlayer p, ItemStack stack) {
        // InventoryPlayer discards overflow in creative, so insert through RNT's inventory helper.
        ItemStack remainder = com.hbm.util.InventoryUtil.tryAddItemToInventory(p.inventory.mainInventory, stack);
        if(remainder != null) p.dropPlayerItemWithRandomChoice(remainder, false);
        p.inventory.markDirty(); p.inventoryContainer.detectAndSendChanges();
    }
    public static void message(EntityPlayer player, String key, Object... args) { player.addChatMessage(new ChatComponentTranslation(key, args)); }

    public static void clearDevice(EntityLivingBase e) {
        RestraintState s = RestraintState.get(e);
        s.device = false; s.deviceToken = null; s.anchored = false;
        e.motionX = e.motionY = e.motionZ = 0;
        changed(e);
    }
    private static void clearLegacy(RestraintState s) {
        s.device = false; s.deviceToken = null; s.escort = null;
        s.cuffs = s.jacket = s.anchored = false;
        s.onset = s.asleep = s.recovery = s.terminal = s.terminalElapsed = 0;
        s.injectionOperator = null;
        s.injectionConfirmStack = null;
    }
    @SubscribeEvent(priority = EventPriority.LOWEST) public void death(LivingDeathEvent event) {
        EntityLivingBase e = event.entityLiving;
        if(e.worldObj.isRemote || event.isCanceled()) return;
        if(e instanceof EntityPlayer) {
            cancelInteraction((EntityPlayer) e);
            releaseOwned((EntityPlayer) e, e.worldObj);
        }
        RestraintState s = RestraintState.get(e);
        if(s.occupied() && s.dimension == e.worldObj.provider.dimensionId && e.worldObj.blockExists(s.x, s.y, s.z)) {
            TileEntity tile = e.worldObj.getTileEntity(s.x, s.y, s.z);
            if(tile instanceof TileEntityRestraintDevice && ((TileEntityRestraintDevice) tile).owns(e)) {
                TileEntityRestraintDevice device = (TileEntityRestraintDevice) tile;
                if(device.isBladeDamage(event.source)) device.bladeDeathEffect(e);
                device.forget();
            }
        }
        if(s.cuffs) e.entityDropItem(new ItemStack(ModItems.handcuffs), 0);
        if(s.jacket) e.entityDropItem(new ItemStack(ModItems.straight_jacket), 0);
        s.stunTicks = 0;
        s.correctStunPosition = false;
        clearLegacy(s);
        changed(e);
    }
}
