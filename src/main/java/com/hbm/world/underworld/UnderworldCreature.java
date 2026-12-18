package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import com.hbm.entity.mob.mythology.MythicGround;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

public abstract class UnderworldCreature extends EntityCreature {
    private static final int ACTION_WATCHER = 24, COILS_WATCHER = 25, SOUL_WATCHER = 26;
    private static final int CLOCK_MASK = 0xFFFFFF;
    private static final int HOSTILE = 1, WINGED = 2, FIXED = 4, ANCHOR = 8, CONDEMNED = 16, CARRIER = 32;
    public static final int IDLE = 0, BITE = 1, LUNGE = 2, CLAW = 3, ROAR = 4, COIL = 5, CAST = 6,
            FLY = 7, PERCH = 8, STRAIN = 9, REGENERATE = 10, CARRY = 11, LOWER = 12;
    static final int LOWER_TICKS = 36;

    public enum Shape {
        HUMANOID, MINOS, HOUND, FERRYMAN, ANGEL, FURY, GORGON, CENTAUR, HARPY, TREE,
        GERYON, DEMON, SERPENT, GIANT, LUCIFER, SOUL, WEIGHT
    }

    public enum SoulStyle {
        WANDERING, HURRICANE, GLUTTON, PUSHER, WRATHFUL, SUBMERGED, ENTOMBED, BLOODBOUND, SCORCHED,
        HERDED, SEWAGE, INVERTED, BACKWARD, PITCH, GILDED, SHED, FLAME, DISCORD, INFECTED,
        CAINA, ANTENORA, PTOLOMEA, JUDECCA;

        boolean fixed() {
            return this == SUBMERGED || this == ENTOMBED || this == BLOODBOUND || this == SEWAGE ||
                    this == INVERTED || this == PITCH || ordinal() >= CAINA.ordinal();
        }
    }

    public enum Kind {
        MINOS("minos", Shape.MINOS, 2.4F, 5.5F, 0x875548, 0xD5B164, 120, 0, FIXED | ANCHOR),
        CERBERUS("cerberus", Shape.HOUND, 3.1F, 3.7F, 0x312831, 0xCD4626, 180, 12, HOSTILE | ANCHOR),
        PLUTUS("plutus", Shape.DEMON, 1.65F, 3.2F, 0x604A37, 0xB69A55, 84, 9, HOSTILE | ANCHOR),
        FALLEN_ANGEL("fallen_angel", Shape.ANGEL, .95F, 2.65F, 0x4D4D60, 0x797785, 34, 6, HOSTILE | WINGED),
        ALECTO("alecto", Shape.FURY, .84F, 2.25F, 0x813D3E, 0x9C7242, 52, 7, HOSTILE | WINGED | ANCHOR),
        MEGAERA("megaera", Shape.FURY, .84F, 2.25F, 0x57436B, 0xA76C9D, 52, 7, HOSTILE | WINGED | ANCHOR),
        TISIPHONE("tisiphone", Shape.FURY, .84F, 2.25F, 0x4C6548, 0xA2654C, 52, 7, HOSTILE | WINGED | ANCHOR),
        MEDUSA("medusa", Shape.GORGON, 1.15F, 2.75F, 0x365446, 0xA6C459, 90, 5, HOSTILE | ANCHOR),
        HEAVENLY_ANGEL("heavenly_angel", Shape.ANGEL, .95F, 2.9F, 0xEBE0B3, 0xFFF5D6, 80, 0, FIXED | WINGED | ANCHOR),
        CENTAUR("centaur", Shape.CENTAUR, 1.25F, 2.65F, 0x685244, 0xA69372, 38, 6, HOSTILE),
        CHIRON("chiron", Shape.CENTAUR, 1.65F, 3.35F, 0x59504B, 0xD8C49C, 82, 8, ANCHOR),
        NESSUS("nessus", Shape.CENTAUR, 1.55F, 3.05F, 0x8A462F, 0xCC9965, 70, 7, FIXED | ANCHOR | CARRIER),
        PHOLUS("pholus", Shape.CENTAUR, 1.6F, 3.15F, 0x48382E, 0xB07B50, 72, 8, HOSTILE | ANCHOR),
        HARPY("harpy", Shape.HARPY, .87F, 1.65F, 0x584439, 0x907856, 25, 5, HOSTILE | WINGED),
        LIVING_TREE("living_tree", Shape.TREE, 1.1F, 4.65F, 0x493A2C, 0x837160, 46, 0, FIXED | CONDEMNED),
        CAPANEUS("capaneus", Shape.GIANT, 2.6F, 5.8F, 0x8B4437, 0xDAAC71, 105, 8, FIXED | ANCHOR),
        GERYON("geryon", Shape.GERYON, 3.9F, 4.5F, 0x775744, 0x759151, 165, 0, FIXED | WINGED | ANCHOR | CARRIER),
        INFERNAL_DEMON("infernal_demon", Shape.DEMON, .92F, 2.4F, 0x692F31, 0x9B3E25, 30, 6, HOSTILE),
        MALEBRANCHE("malebranche", Shape.DEMON, 1.02F, 2.45F, 0x4F3540, 0xB63731, 42, 8, HOSTILE | WINGED),
        MALACODA("malacoda", Shape.DEMON, 1.55F, 3.35F, 0x432A37, 0xCC452B, 115, 10, HOSTILE | WINGED | ANCHOR),
        INFERNAL_SERPENT("infernal_serpent", Shape.SERPENT, 1.1F, .8F, 0x635C37, 0xB6AA65, 29, 5, HOSTILE),
        GIANT("giant", Shape.GIANT, 3.4F, 7.5F, 0x655147, 0xA48C73, 110, 12, HOSTILE),
        NIMROD("nimrod", Shape.GIANT, 4.5F, 10.2F, 0x715742, 0xB69671, 160, 0, FIXED | ANCHOR),
        EPHIALTES("ephialtes", Shape.GIANT, 4.8F, 10.5F, 0x5F4B46, 0x938488, 170, 0, FIXED | ANCHOR),
        ANTAEUS("antaeus", Shape.GIANT, 4.4F, 9.8F, 0x8E694C, 0xB69463, 155, 0, FIXED | ANCHOR | CARRIER),
        LUCIFER("lucifer", Shape.LUCIFER, 7.8F, 24F, 0x4C414F, 0xA8B2CA, 350, 0, FIXED | ANCHOR),
        CONDEMNED_SOUL("condemned_soul", Shape.SOUL, .56F, 1.73F, 0x877967, 0xBEB7AE, 16, 2, CONDEMNED),
        JUDAS("judas", Shape.SOUL, .64F, 1.8F, 0xB49871, 0x55392E, 24, 0, FIXED | CONDEMNED | ANCHOR),
        BRUTUS("brutus", Shape.SOUL, .64F, 1.8F, 0x808D9E, 0x3C4E5E, 24, 0, FIXED | CONDEMNED | ANCHOR),
        CASSIUS("cassius", Shape.SOUL, .64F, 1.8F, 0xCFBC8E, 0x9B633B, 24, 0, FIXED | CONDEMNED | ANCHOR),
        STONE_WEIGHT("stone_weight", Shape.WEIGHT, 1.52F, 1.45F, 0x696354, 0x9B9069, 40, 0, 0);

        public final String id;
        public final Shape model;
        public final float width, height;
        public final int color, accent;
        private final int health, damage, flags;

        Kind(String id, Shape model, float width, float height, int color, int accent, int health, int damage, int flags) {
            this.id = id;
            this.model = model;
            this.width = width;
            this.height = height;
            this.color = color;
            this.accent = accent;
            this.health = health;
            this.damage = damage;
            this.flags = flags;
        }

        boolean has(int flag) { return (flags & flag) != 0; }
        public boolean isUnique() { return has(ANCHOR); }
    }

    private final Kind kind;
    private double homeX, homeY, homeZ;
    private boolean hasHome;
    private boolean landmarkInhabitant;
    private boolean simulated = true;
    private int scanDelay, moveDelay, attackDelay, regenerationTicks, distractionTicks, obstructionTicks;
    private int nextDialogue;
    private double flightX, flightY, flightZ;
    private ChunkCoordinates passageEnd;
    private int passageAge;
    private double passageCruiseY;

    protected UnderworldCreature(World world, Kind kind) {
        super(world);
        this.kind = kind;
        setSize(kind.width, kind.height);
        experienceValue = 0;
        isImmuneToFire = true;
        if (kind == Kind.LUCIFER || kind.height >= 7F) renderDistanceWeight = 3D;
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(
                kind.health * (kind.isUnique() ? UnderworldConfig.bossHealth : 1D));
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(kind == Kind.STONE_WEIGHT ? .06 : .25);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(kind.width > 1.4F ? .8 : .2);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(
                kind.damage * (kind.isUnique() ? UnderworldConfig.bossDamage : 1D));
        setHealth(getMaxHealth());
        if (kind == Kind.JUDAS || kind == Kind.BRUTUS || kind == Kind.CASSIUS) setSoul(SoulStyle.JUDECCA, 0);
    }

    @Override protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage);
    }

    @Override protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(ACTION_WATCHER, 0);
        dataWatcher.addObject(COILS_WATCHER, (byte) 0);
        dataWatcher.addObject(SOUL_WATCHER, (byte) 0);
    }

    public final Kind kind() { return kind; }
    public final int animation() { return dataWatcher.getWatchableObjectInt(ACTION_WATCHER) >>> 24; }
    public final int actionAge() {
        int age = (clock() - (dataWatcher.getWatchableObjectInt(ACTION_WATCHER) & CLOCK_MASK)) & CLOCK_MASK;
        return age > CLOCK_MASK / 2 ? 0 : age;
    }
    public final int coils() { return dataWatcher.getWatchableObjectByte(COILS_WATCHER); }
    public final int soulFaction() { return (dataWatcher.getWatchableObjectByte(SOUL_WATCHER) & 0x40) >>> 6; }
    public final SoulStyle soulStyle() {
        int style = dataWatcher.getWatchableObjectByte(SOUL_WATCHER) & 0x3F;
        return style < SOUL_STYLES.length ? SOUL_STYLES[style] : SoulStyle.WANDERING;
    }
    public final boolean isFlying() { return animation() == FLY || kind.has(WINGED) && animation() == LUNGE; }

    private static final SoulStyle[] SOUL_STYLES = SoulStyle.values();

    private int clock() { return (int) worldObj.getTotalWorldTime() & CLOCK_MASK; }

    private void action(int action) {
        dataWatcher.updateObject(ACTION_WATCHER, (action << 24) | clock());
    }

    void setSoul(SoulStyle style, int faction) {
        dataWatcher.updateObject(SOUL_WATCHER, (byte) (style.ordinal() | (faction & 1) << 6));
    }

    void setHome(boolean landmark) {
        hasHome = true;
        landmarkInhabitant = landmark;
        homeX = posX;
        homeY = posY;
        homeZ = posZ;
        if (landmark) identifyLandmark();
    }

    private void identifyLandmark() {
        if (kind.isUnique() && !kind.has(CONDEMNED)) {
            if (!hasCustomNameTag()) setCustomNameTag(getCommandSenderName());
            setAlwaysRenderNameTag(true);
        }
    }

    boolean isLandmarkInhabitant() { return landmarkInhabitant; }

    public final void beginJudgment(int numberOfCoils) {
        if (worldObj.isRemote || kind != Kind.MINOS) return;
        dataWatcher.updateObject(COILS_WATCHER, (byte) MathHelper.clamp_int(numberOfCoils, 1, 9));
        action(COIL);
        playSound(voice() + ".attack", 1.4F, .77F);
    }

    public final void gesture() {
        if (!worldObj.isRemote) action(CAST);
    }

    @Override protected boolean isAIEnabled() { return true; }
    @Override protected boolean canDespawn() { return !kind.isUnique() && kind != Kind.LIVING_TREE; }
    @Override public boolean canBePushed() { return !isFixed() && !inPassage(); }
    @Override public boolean isPushedByWater() { return !isFixed() && !inPassage(); }
    @Override public boolean canBreatheUnderwater() { return true; }
    @Override public boolean isEntityInsideOpaqueBlock() { return !isFixed() && super.isEntityInsideOpaqueBlock(); }
    @Override public int getMaxSpawnedInChunk() { return 2; }
    @Override protected void dropFewItems(boolean hitByPlayer, int looting) { }
    @Override protected void dropEquipment(boolean hitByPlayer, int looting) { }
    @Override protected void fall(float distance) {
        if (!kind.has(WINGED) && !inPassage() && !kind.has(CONDEMNED)) super.fall(distance);
    }

    @Override public String getCommandSenderName() {
        return hasCustomNameTag() ? getCustomNameTag() :
                net.minecraft.util.StatCollector.translateToLocal("entity.hbm.inferno_" + kind.id + ".name");
    }

    @Override protected String getLivingSound() { return simulated && kind != Kind.LUCIFER ? voice() + ".idle" : null; }
    @Override protected String getHurtSound() { return voice() + ".hurt"; }
    @Override protected String getDeathSound() { return voice() + ".death"; }
    @Override protected float getSoundVolume() { return kind == Kind.LUCIFER ? 4F : kind.model == Shape.GIANT ? 1.6F : .85F; }
    @Override protected float getSoundPitch() { return kind.height >= 5F ? .77F : super.getSoundPitch(); }
    private String voice() { return "hbm:underworld.creature." + kind.id; }

    @Override protected boolean interact(EntityPlayer player) {
        if (kind == Kind.CERBERUS && suitableFood(player.getCurrentEquippedItem())) {
            if (!worldObj.isRemote) {
                if (!player.capabilities.isCreativeMode && --player.getCurrentEquippedItem().stackSize <= 0)
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                distract();
            }
            return true;
        }
        if (!kind.isUnique() && kind != Kind.LIVING_TREE) return super.interact(player);
        if (worldObj.isRemote) return true;
        if (player instanceof EntityPlayerMP && UnderworldProgress.interact((EntityPlayerMP) player, this)) return true;
        if (ticksExisted >= nextDialogue) {
            nextDialogue = ticksExisted + 35;
            if (kind == Kind.NIMROD) {
                action(CAST);
                playSound("hbm:block.hornFarSingle", 2F, .64F);
            } else if (!kind.has(HOSTILE)) action(kind == Kind.HEAVENLY_ANGEL ? CAST : STRAIN);
            player.addChatMessage(new ChatComponentTranslation("underworld.creature." + kind.id + ".dialogue"));
        }
        return true;
    }

    public boolean isProtectedCreature() {
        return kind == Kind.LUCIFER || kind == Kind.STONE_WEIGHT || kind == Kind.MINOS || kind == Kind.HEAVENLY_ANGEL ||
                kind.has(CARRIER) || kind == Kind.NIMROD || kind == Kind.EPHIALTES ||
                kind == Kind.CAPANEUS;
    }

    @Override public boolean attackEntityFrom(DamageSource source, float amount) {
        if (isProtectedCreature()) return false;
        if (kind.has(CONDEMNED) && !worldObj.isRemote) {
            if (regenerationTicks > 0) return false;
            if (amount >= getHealth() || kind == Kind.LIVING_TREE) {
                regenerationTicks = 55 + rand.nextInt(45);
                setHealth(Math.max(1F, getHealth() - amount));
                action(REGENERATE);
                playSound(voice() + ".hurt", .9F, .65F);
                regenerationParticles();
                return true;
            }
            // Armor and invulnerability processing are still native for a nonlethal hit.
            amount = Math.min(amount, getHealth() - .5F);
        }
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && !worldObj.isRemote && kind.has(HOSTILE) && source.getEntity() instanceof EntityLivingBase
                && mayAttack((EntityLivingBase) source.getEntity())) setAttackTarget((EntityLivingBase) source.getEntity());
        return hurt;
    }

    @Override public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (dead && !worldObj.isRemote && kind.isUnique() && source.getEntity() instanceof EntityPlayerMP &&
                !(source.getEntity() instanceof FakePlayer))
            UnderworldProgress.guardianDefeated((EntityPlayerMP) source.getEntity(), this);
    }

    private void regenerationParticles() {
        if (!(worldObj instanceof WorldServer) || UnderworldConfig.particleDensity <= 0) return;
        String particle = soulStyle() == SoulStyle.DISCORD && UnderworldConfig.gore ? "reddust" : "smoke";
        ((WorldServer) worldObj).func_147487_a(particle, posX, posY + height * .45, posZ,
                Math.max(1, UnderworldConfig.particleDensity / 10), width * .3, height * .24, width * .3, .02);
    }

    @Override public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && passageEnd != null && isEntityAlive()) movePassenger();
    }

    @Override protected void updateAITasks() {
        if (!hasHome) setHome(false);
        if (regenerationTicks > 0 && --regenerationTicks == 0) {
            setHealth(getMaxHealth());
            action(IDLE);
        }
        if (ticksExisted % 20 == 1) simulated = worldObj.getClosestPlayerToEntity(this, UnderworldConfig.simulationDistance) != null;
        if (passageEnd != null) return;
        if (!simulated) {
            getNavigator().clearPathEntity();
            setAttackTarget(null);
            return;
        }
        super.updateAITasks();
        leash();
        if (animation() == COIL && actionAge() >= 80) {
            action(IDLE);
            dataWatcher.updateObject(COILS_WATCHER, (byte) 0);
        }
        if (animation() == STRAIN && actionAge() > 25) action(IDLE);
        if (isFixed()) {
            idleAtPunishment();
            return;
        }
        if (kind == Kind.CERBERUS && (distractionTicks > 0 || ticksExisted % 13 == 4 && findFood())) {
            distractionTicks--;
            return;
        }
        if (attackDelay > 0) attackDelay--;
        EntityLivingBase target = getAttackTarget();
        if (target != null && (!mayAttack(target) || !withinHome(target.posX, target.posZ, leashDistance()))) {
            setAttackTarget(null);
            target = null;
        }
        if (target == null && --scanDelay <= 0) {
            scanDelay = 12 + rand.nextInt(16);
            target = findTarget();
            setAttackTarget(target);
        }
        if (isCombatAction()) {
            tickAttack(target);
        } else if (regenerationTicks == 0) {
            if (target == null) roam();
            else approach(target);
        }
    }

    private boolean isFixed() {
        return kind.has(FIXED) || kind.has(CONDEMNED) && soulStyle().fixed();
    }

    private void idleAtPunishment() {
        getNavigator().clearPathEntity();
        if (animation() == STRAIN && actionAge() > 22 || animation() == CAST && actionAge() > 30) action(IDLE);
        if (ticksExisted % 38 == 5 && soulStyle() == SoulStyle.SUBMERGED && worldObj instanceof WorldServer
                && UnderworldConfig.particleDensity > 0)
            ((WorldServer) worldObj).func_147487_a("bubble", posX, posY + .7, posZ, 3, .3, .3, .3, .13);
    }

    private boolean isCombatAction() {
        int action = animation();
        return action == BITE || action == LUNGE || action == CLAW || action == ROAR || action == CAST;
    }

    private EntityLivingBase findTarget() {
        if (kind == Kind.HARPY) tendLivingTrees();
        if (kind == Kind.STONE_WEIGHT || kind.has(CONDEMNED) && soulStyle() == SoulStyle.PUSHER) return null;
        if (kind.has(CONDEMNED) && soulStyle() == SoulStyle.WRATHFUL) return rivalSoul();
        if (!kind.has(HOSTILE)) return null;
        double range = kind == Kind.MEDUSA ? Math.max(14, UnderworldConfig.petrifyRange) : 22;
        if (kind.model == Shape.FURY) {
            for (Object entry : worldObj.getEntitiesWithinAABB(UnderworldCreature.class, boundingBox.expand(10, 4, 10))) {
                UnderworldCreature ally = (UnderworldCreature) entry;
                EntityLivingBase target = ally.getAttackTarget();
                if (ally != this && ally.kind.model == Shape.FURY && target != null && mayAttack(target)
                        && getDistanceSqToEntity(target) < range * range) return target;
            }
        }
        EntityLivingBase best = null;
        double bestDistance = range * range;
        for (Object entry : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(range, 7, range))) {
            EntityLivingBase candidate = (EntityLivingBase) entry;
            double distance = getDistanceSqToEntity(candidate);
            if (distance < bestDistance && mayAttack(candidate) && canSee(candidate)) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }

    private boolean mayAttack(EntityLivingBase candidate) {
        if (candidate == this || !candidate.isEntityAlive()) return false;
        if (candidate instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) candidate;
            if (player.capabilities.disableDamage || player.ridingEntity instanceof UnderworldFerry ||
                    player.ridingEntity instanceof UnderworldCreature && ((UnderworldCreature) player.ridingEntity).inPassage() ||
                    UnderworldProgress.sneakingPastGuardian(player, kind) ||
                    UnderworldProgress.guardianCompleted(player, kind)) return false;
            boolean gateGuard = kind == Kind.FALLEN_ANGEL || kind.model == Shape.FURY;
            UnderworldRegion region = UnderworldRegion.at(MathHelper.floor_double(posX), MathHelper.floor_double(posZ));
            return !gateGuard || region != UnderworldRegion.DIS || !UnderworldProgress.authorizedDisGate(player);
        }
        if (!(candidate instanceof UnderworldCreature)) return false;
        UnderworldCreature intended = (UnderworldCreature) candidate;
        if (!intended.kind.has(CONDEMNED) || intended.regenerationTicks > 0) return false;
        if (kind == Kind.CERBERUS) return intended.soulStyle() == SoulStyle.GLUTTON;
        if (kind.model == Shape.CENTAUR && kind.has(HOSTILE)) return intended.soulStyle() == SoulStyle.BLOODBOUND;
        if (kind == Kind.INFERNAL_DEMON) return intended.soulStyle() == SoulStyle.HERDED || intended.soulStyle() == SoulStyle.DISCORD;
        if (kind == Kind.MALEBRANCHE || kind == Kind.MALACODA) return intended.soulStyle() == SoulStyle.PITCH;
        if (kind == Kind.INFERNAL_SERPENT) return intended.soulStyle() == SoulStyle.SHED;
        return kind.has(CONDEMNED) && soulStyle() == SoulStyle.WRATHFUL
                && intended.soulStyle() == SoulStyle.WRATHFUL && soulFaction() != intended.soulFaction();
    }

    private EntityLivingBase rivalSoul() {
        for (Object entry : worldObj.getEntitiesWithinAABB(UnderworldCreature.class, boundingBox.expand(13, 4, 13))) {
            UnderworldCreature soul = (UnderworldCreature) entry;
            if (mayAttack(soul) && canSee(soul)) return soul;
        }
        return null;
    }

    private void tendLivingTrees() {
        if (rand.nextInt(3) != 0) return;
        for (Object entry : worldObj.getEntitiesWithinAABB(UnderworldCreature.class, boundingBox.expand(10, 6, 10))) {
            UnderworldCreature tree = (UnderworldCreature) entry;
            if (tree.kind != Kind.LIVING_TREE || !canSee(tree)) continue;
            if (getDistanceSqToEntity(tree) < 4 * 4) {
                tree.attackEntityFrom(DamageSource.causeMobDamage(this), 2F);
                flightTo(tree.posX, tree.posY + tree.height + 1, tree.posZ);
            } else if (animation() == IDLE || animation() == PERCH) {
                flightTo(tree.posX, tree.posY + tree.height + 1, tree.posZ);
            }
            return;
        }
    }

    private void roam() {
        if (isFlying() && tickFlight()) return;
        if (--moveDelay > 0) return;
        moveDelay = 36 + rand.nextInt(52);
        if (kind == Kind.STONE_WEIGHT) return;
        if (kind == Kind.HARPY || kind.has(WINGED) && rand.nextInt(3) == 0 || soulStyle() == SoulStyle.HURRICANE) {
            double dx = homeX + rand.nextInt(13) - 6, dz = homeZ + rand.nextInt(13) - 6;
            double y = homeY + (kind == Kind.HARPY ? 6 : 3) + rand.nextInt(3);
            flightTo(dx, y, dz);
        } else if (soulStyle() == SoulStyle.PUSHER) {
            moveDelay = 8 + rand.nextInt(5);
            pushWeight();
        } else if (getNavigator().noPath()) {
            MythicGround.wander(this, soulStyle() == SoulStyle.GILDED ? .38 : .65);
        }
    }

    private void pushWeight() {
        UnderworldCreature weight = null;
        double distance = 12 * 12;
        for (Object entry : worldObj.getEntitiesWithinAABB(UnderworldCreature.class, boundingBox.expand(12, 4, 12))) {
            UnderworldCreature candidate = (UnderworldCreature) entry;
            double candidateDistance = getDistanceSqToEntity(candidate);
            if (candidate.kind == Kind.STONE_WEIGHT && candidate.soulFaction() == soulFaction() && candidateDistance < distance) {
                weight = candidate;
                distance = candidateDistance;
            }
        }
        if (weight == null) {
            MythicGround.wander(this, .48);
            return;
        }
        double direction = soulFaction() == 0 ? 1D : -1D;
        if (distance > 2.2 * 2.2) {
            MythicGround.path(this, weight.posX - direction, weight.posY, weight.posZ, .7);
        } else {
            action(STRAIN);
            weight.motionX = MathHelper.clamp_double(weight.motionX + direction * .19, -.32, .32);
            getLookHelper().setLookPositionWithEntity(weight, 25, 18);
            if (rand.nextInt(8) == 0) playSound(voice() + ".attack", .52F, .63F);
        }
    }

    @Override public void applyEntityCollision(Entity other) {
        super.applyEntityCollision(other);
        if (kind == Kind.STONE_WEIGHT && other instanceof UnderworldCreature && !worldObj.isRemote) {
            UnderworldCreature opposing = (UnderworldCreature) other;
            if (opposing.kind == Kind.STONE_WEIGHT && opposing.soulFaction() != soulFaction() && ticksExisted % 18 == 1) {
                motionX *= -.65;
                opposing.motionX *= -.65;
                playSound(voice() + ".attack", .75F, .66F);
            }
        }
    }

    private void approach(EntityLivingBase target) {
        double distance = getDistanceSqToEntity(target);
        double reach = kind.width * .5 + 1.65;
        getLookHelper().setLookPositionWithEntity(target, 32, 35);
        if (attackDelay == 0 && canSee(target)) {
            if (kind == Kind.MEDUSA && target instanceof EntityPlayerMP &&
                    distance <= UnderworldConfig.petrifyRange * UnderworldConfig.petrifyRange && meetsGaze((EntityPlayerMP) target)) {
                strike(CAST);
                return;
            }
            if (kind.model == Shape.CENTAUR && distance > reach * reach && distance < 14 * 14) {
                strike(CAST);
                return;
            }
            if (kind == Kind.CERBERUS && distance <= 11 * 11 && distance > reach * reach) {
                strike(rand.nextInt(3) == 0 ? ROAR : LUNGE);
                return;
            }
            if ((kind == Kind.HARPY || kind.model == Shape.FURY) && distance < 7 * 7 && distance > reach * reach) {
                strike(LUNGE);
                return;
            }
            if (distance <= reach * reach) {
                strike(kind == Kind.CERBERUS ? rand.nextBoolean() ? BITE : CLAW :
                        kind == Kind.INFERNAL_SERPENT ? BITE : CLAW);
                return;
            }
        }
        if (isFlying() && tickFlight()) return;
        if (--moveDelay > 0) return;
        moveDelay = 13 + rand.nextInt(12);
        if (kind.has(WINGED) && (target.posY - posY > 2 || kind == Kind.HARPY || rand.nextInt(4) == 0))
            flightTo(target.posX, target.posY + 3, target.posZ);
        else
            MythicGround.path(this, target.posX, target.boundingBox.minY, target.posZ, 1.12);
    }

    private void strike(int attack) {
        action(attack);
        moveDelay = 0;
        getNavigator().clearPathEntity();
        playSound(voice() + ".attack", kind == Kind.CERBERUS && attack == ROAR ? 2.2F : 1F, getSoundPitch());
    }

    private void tickAttack(EntityLivingBase target) {
        int attack = animation(), age = actionAge();
        if (age >= (attack == ROAR ? 34 : attack == LUNGE ? 28 : 23)) {
            attackDelay = kind.model == Shape.FURY ? 16 + (kind.ordinal() - Kind.ALECTO.ordinal()) * 8 : 18;
            action(IDLE);
            return;
        }
        if (target == null) return;
        getLookHelper().setLookPositionWithEntity(target, 34F, 30F);
        if (age == 7 && attack == LUNGE && canSee(target)) {
            double dx = target.posX - posX, dz = target.posZ - posZ;
            double length = Math.max(.01, Math.sqrt(dx * dx + dz * dz));
            motionX = .59 * dx / length;
            motionY = kind.has(WINGED) ? MathHelper.clamp_double((target.posY - posY) * .19, -.46, .36) : .32;
            motionZ = .59 * dz / length;
        }
        if (age != (attack == LUNGE ? 16 : 11) || !canSee(target)) return;
        if (attack == CAST && kind == Kind.MEDUSA) {
            if (target instanceof EntityPlayerMP) petrify((EntityPlayerMP) target);
        } else if (attack == CAST) {
            fireArrow(target);
        } else if (attack == ROAR) {
            roar();
        } else {
            double reach = kind.width * .5 + (attack == LUNGE ? 2.5 : 1.8);
            if (getDistanceSqToEntity(target) <= reach * reach) hit(target, attack == LUNGE ? 1.25F : 1F, attack == CLAW);
        }
    }

    private void hit(EntityLivingBase target, float multiplier, boolean sweep) {
        float amount = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue() * multiplier;
        if (!target.attackEntityFrom(DamageSource.causeMobDamage(this), amount)) return;
        if (sweep) pushAway(target, .48, .17);
        if (kind == Kind.INFERNAL_SERPENT) {
            if (target instanceof UnderworldCreature) {
                UnderworldCreature soul = (UnderworldCreature) target;
                if (soul.kind.has(CONDEMNED)) {
                    soul.regenerationTicks = Math.max(48, soul.regenerationTicks);
                    soul.action(REGENERATE);
                    soul.regenerationParticles();
                }
            } else {
                UnderworldTransformation.apply(target);
            }
        }
    }

    private void roar() {
        for (Object entry : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(8, 4, 8))) {
            EntityLivingBase target = (EntityLivingBase) entry;
            if (mayAttack(target) && getDistanceSqToEntity(target) < 8 * 8 && canSee(target)) {
                hit(target, .38F, false);
                pushAway(target, .72, .2);
            }
        }
    }

    private void fireArrow(EntityLivingBase target) {
        EntityArrow arrow = new EntityArrow(worldObj, this, target, 1.55F, 5F);
        arrow.setDamage(getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue() * .33);
        worldObj.spawnEntityInWorld(arrow);
    }

    private boolean meetsGaze(EntityPlayerMP player) {
        Vec3 look = player.getLookVec();
        Vec3 gaze = Vec3.createVectorHelper(posX - player.posX, posY + getEyeHeight() - player.posY - player.getEyeHeight(),
                posZ - player.posZ).normalize();
        return gaze.dotProduct(look) > .95 && player.canEntityBeSeen(this);
    }

    private void petrify(EntityPlayerMP player) {
        double range = UnderworldConfig.petrifyRange;
        int duration = UnderworldConfig.petrifyDuration;
        if (duration <= 0 || player.capabilities.disableDamage || getDistanceSqToEntity(player) > range * range ||
                UnderworldTransformation.isPetrified(player) ||
                !meetsGaze(player)) return;
        UnderworldTransformation.petrify(player, duration);
    }

    private void pushAway(Entity target, double force, double lift) {
        double dx = target.posX - posX, dz = target.posZ - posZ;
        double length = Math.max(.01, Math.sqrt(dx * dx + dz * dz));
        target.addVelocity(dx * force / length, lift, dz * force / length);
        target.velocityChanged = true;
    }

    private static boolean suitableFood(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ItemFood && stack.getItem() != Items.spider_eye;
    }

    private boolean findFood() {
        for (Object entry : worldObj.getEntitiesWithinAABB(EntityItem.class, boundingBox.expand(9, 4, 9))) {
            EntityItem item = (EntityItem) entry;
            ItemStack stack = item.getEntityItem();
            if (item.isDead || !suitableFood(stack) || !canSee(item)) continue;
            if (getDistanceSqToEntity(item) <= 3.5 * 3.5) {
                if (--stack.stackSize <= 0) item.setDead();
                else item.setEntityItemStack(stack.copy());
                distract();
            } else {
                MythicGround.path(this, item.posX, item.posY, item.posZ, 1.16);
                distractionTicks = 18;
                setAttackTarget(null);
                action(IDLE);
            }
            return true;
        }
        return false;
    }

    private void distract() {
        distractionTicks = 130;
        setAttackTarget(null);
        getNavigator().clearPathEntity();
        action(BITE);
        playSound("random.eat", 1.2F, .65F);
    }

    private void flightTo(double x, double y, double z) {
        if (!withinHome(x, z, leashDistance()) || !worldObj.blockExists(MathHelper.floor_double(x), MathHelper.floor_double(y),
                MathHelper.floor_double(z))) return;
        flightX = x;
        flightY = y;
        flightZ = z;
        getNavigator().clearPathEntity();
        action(FLY);
    }

    private boolean tickFlight() {
        double dx = flightX - posX, dy = flightY - posY, dz = flightZ - posZ;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length <= 1.3 || actionAge() > 100 || isCollidedHorizontally && actionAge() > 12) {
            action(kind == Kind.HARPY ? PERCH : IDLE);
            motionX *= .4;
            motionZ *= .4;
            return false;
        }
        double vx = dx * .28 / length, vy = dy * .28 / length, vz = dz * .28 / length;
        if (!loaded(boundingBox.addCoord(vx * 2, vy * 2, vz * 2))) {
            action(IDLE);
            return false;
        }
        if (!worldObj.getCollidingBoundingBoxes(this, boundingBox.addCoord(vx, vy, vz)).isEmpty()) {
            vx *= .25;
            vz *= .25;
            vy = .25;
        }
        motionX = vx + motionX * .22;
        motionY = vy + .075;
        motionZ = vz + motionZ * .22;
        if (Math.abs(dx) + Math.abs(dz) > .05) rotationYaw = (float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90;
        return true;
    }

    @Override public void moveEntity(double x, double y, double z) {
        if (kind == null || worldObj.isRemote) {
            super.moveEntity(x, y, z);
            return;
        }
        if (inPassage()) return;
        if (isFixed()) {
            motionX = motionY = motionZ = 0;
            return;
        }
        if (loaded(boundingBox.addCoord(x, y, z))) super.moveEntity(x, y, z);
        else motionX = motionY = motionZ = 0;
    }

    private int leashDistance() { return landmarkInhabitant ? (kind.isUnique() ? 16 : 12) : kind.has(CONDEMNED) ? 21 : 32; }

    private boolean withinHome(double x, double z, int radius) {
        if (!hasHome || !(worldObj.provider instanceof WorldProviderUnderworld)) return true;
        double dx = x - homeX, dz = z - homeZ;
        if (dx * dx + dz * dz > radius * radius) return false;
        return UnderworldRegion.at(MathHelper.floor_double(x), MathHelper.floor_double(z)) ==
                UnderworldRegion.at(MathHelper.floor_double(homeX), MathHelper.floor_double(homeZ));
    }

    private void leash() {
        boolean awayFromDock = kind == Kind.NESSUS && landmarkInhabitant &&
                getDistanceSq(homeX, homeY, homeZ) > 1D;
        if (!awayFromDock && withinHome(posX, posZ, leashDistance()) && posY > homeY - 14) return;
        if (worldObj.blockExists(MathHelper.floor_double(homeX), MathHelper.floor_double(homeY), MathHelper.floor_double(homeZ))) {
            setPositionAndUpdate(homeX, homeY, homeZ);
            motionX = motionY = motionZ = 0;
            getNavigator().clearPathEntity();
            setAttackTarget(null);
            if (animation() == FLY) action(IDLE);
        }
    }

    private boolean canSee(Entity target) {
        return loaded(boundingBox.addCoord(target.posX - posX, target.posY - posY, target.posZ - posZ)) &&
                getEntitySenses().canSee(target);
    }

    private boolean loaded(AxisAlignedBB bounds) {
        return worldObj.checkChunksExist(MathHelper.floor_double(bounds.minX), 0, MathHelper.floor_double(bounds.minZ),
                MathHelper.floor_double(bounds.maxX), 255, MathHelper.floor_double(bounds.maxZ));
    }

    public final boolean beginPassage(EntityPlayerMP player, ChunkCoordinates end) {
        if (worldObj.isRemote || !kind.has(CARRIER) || passageEnd != null || riddenByEntity != null || player.ridingEntity != null
                || player.worldObj != worldObj || getDistanceSqToEntity(player) > 13 * 13 || !player.isEntityAlive()) return false;
        if (!hasHome) setHome(false);
        player.mountEntity(this);
        if (player.ridingEntity != this) return false;
        passageEnd = end;
        passageAge = obstructionTicks = 0;
        double lift = kind == Kind.GERYON ? 7D : .15D;
        passageCruiseY = Math.max(posY, end.posY) + lift;
        getNavigator().clearPathEntity();
        action(kind == Kind.GERYON ? FLY : kind == Kind.ANTAEUS ? CARRY : STRAIN);
        return true;
    }

    public final boolean inPassage() { return passageEnd != null; }

    private void movePassenger() {
        if (!(riddenByEntity instanceof EntityPlayerMP) || !riddenByEntity.isEntityAlive()
                || riddenByEntity.worldObj != worldObj || riddenByEntity.ridingEntity != this || ++passageAge > 2200) {
            endPassage(false);
            return;
        }
        EntityPlayerMP passenger = (EntityPlayerMP) riddenByEntity;
        passenger.fallDistance = 0;
        passenger.setAir(300);
        passenger.extinguish();
        if (animation() == LOWER) {
            AxisAlignedBB rider = riderBounds(passenger, posX, posY, posZ, rotationYaw);
            if (!loaded(rider) || !worldObj.func_147461_a(rider).isEmpty()) {
                endPassage(false);
                return;
            }
            if (actionAge() >= LOWER_TICKS) endPassage(true);
            else updateRiderPosition();
            return;
        }
        double dx = passageEnd.posX + .5 - posX, dz = passageEnd.posZ + .5 - posZ;
        double length = Math.sqrt(dx * dx + dz * dz);
        double routeY = length > .72 ? passageCruiseY : passageEnd.posY;
        double dy = routeY - posY;
        if (length < .72 && Math.abs(dy) < .75) {
            if (kind == Kind.ANTAEUS) action(LOWER);
            else endPassage(true);
            return;
        }
        double speed = kind == Kind.NESSUS ? .39 : kind == Kind.ANTAEUS ? .36 : .6;
        double vx = length < speed ? dx : dx / length * speed;
        double vz = length < speed ? dz : dz / length * speed;
        double vy = MathHelper.clamp_double(dy, -.48, .55);
        if (dy > .35 && kind == Kind.GERYON) vx = vz = 0D;
        float yaw = length < .05 ? rotationYaw : (float) (Math.atan2(dz, dx) * 180F / Math.PI) - 90F;
        AxisAlignedBB next = boundingBox.getOffsetBoundingBox(vx, vy, vz).expand(.15, 0, .15)
                .func_111270_a(riderBounds(passenger, posX + vx, posY + vy, posZ + vz, yaw));
        if (!loaded(next)) {
            if (++obstructionTicks >= 100) endPassage(false);
            return;
        }
        if (!worldObj.func_147461_a(next).isEmpty()) {
            // Keep a higher flight altitude once a ledge requires it. Lower only over the landing.
            if (kind == Kind.GERYON && length > .72 && Math.abs(dy) < .35
                    && passageCruiseY < Math.max(homeY, passageEnd.posY) + 19) {
                AxisAlignedBB above = boundingBox.getOffsetBoundingBox(0, .5, 0)
                        .func_111270_a(riderBounds(passenger, posX, posY + .5, posZ, yaw));
                if (loaded(above) && worldObj.func_147461_a(above).isEmpty()) passageCruiseY += .5;
            }
            if (++obstructionTicks >= 70) endPassage(false);
            return;
        }
        obstructionTicks = 0;
        setPositionAndRotation(posX + vx, posY + vy, posZ + vz, yaw, 0);
        updateRiderPosition();
    }

    private AxisAlignedBB riderBounds(Entity passenger, double x, double y, double z, float yaw) {
        double reach = riderReach(), halfWidth = passenger.width * .5;
        x -= MathHelper.sin(yaw * (float) Math.PI / 180F) * reach;
        z += MathHelper.cos(yaw * (float) Math.PI / 180F) * reach;
        y += getMountedYOffset();
        return AxisAlignedBB.getBoundingBox(x - halfWidth, y, z - halfWidth,
                x + halfWidth, y + passenger.height, z + halfWidth);
    }

    public float loweringProgress() {
        return animation() == LOWER ? MathHelper.clamp_float(actionAge() / (float) LOWER_TICKS, 0F, 1F) : 0F;
    }

    private double riderReach() {
        return kind == Kind.ANTAEUS ? height * (.19 + loweringProgress() * .12) : 0D;
    }

    @Override public void updateRiderPosition() {
        if (riddenByEntity == null) return;
        double reach = riderReach();
        float yaw = rotationYaw * (float) Math.PI / 180F;
        riddenByEntity.setPosition(posX - MathHelper.sin(yaw) * reach,
                posY + getMountedYOffset() + riddenByEntity.getYOffset(), posZ + MathHelper.cos(yaw) * reach);
        riddenByEntity.fallDistance = 0;
    }

    private void endPassage(boolean finished) {
        passageEnd = null;
        action(IDLE);
        if (riddenByEntity instanceof EntityPlayerMP) {
            EntityPlayerMP passenger = (EntityPlayerMP) riddenByEntity;
            if (finished) UnderworldProgress.finishPassage(passenger, this);
            else if (passenger.isEntityAlive() && passenger.worldObj == worldObj)
                UnderworldProgress.cancelPassage(passenger, this);
            if (passenger.ridingEntity == this) passenger.mountEntity(null);
            passenger.fallDistance = 0;
        }
        if (worldObj.blockExists(MathHelper.floor_double(homeX), MathHelper.floor_double(homeY), MathHelper.floor_double(homeZ)))
            setPositionAndUpdate(homeX, homeY, homeZ);
        else setDead();
    }

    @Override public double getMountedYOffset() {
        switch (kind) {
            case NESSUS: return height * .44;
            case ANTAEUS: return height * (.69 - loweringProgress() * .54);
            case GERYON: return height * .9;
            default: return super.getMountedYOffset();
        }
    }

    @Override public boolean writeToNBTOptional(NBTTagCompound data) {
        return !inPassage() && super.writeToNBTOptional(data);
    }

    @Override public boolean writeMountToNBT(NBTTagCompound data) {
        return !inPassage() && super.writeMountToNBT(data);
    }

    @Override public void writeEntityToNBT(NBTTagCompound data) {
        super.writeEntityToNBT(data);
        data.setBoolean("InfernoHasHome", hasHome);
        data.setBoolean("InfernoLandmark", landmarkInhabitant);
        data.setDouble("InfernoHomeX", homeX);
        data.setDouble("InfernoHomeY", homeY);
        data.setDouble("InfernoHomeZ", homeZ);
        data.setInteger("InfernoRegeneration", regenerationTicks);
        data.setInteger("InfernoSoulStyle", soulStyle().ordinal());
        data.setInteger("InfernoSoulFaction", soulFaction());
    }

    @Override public void readEntityFromNBT(NBTTagCompound data) {
        super.readEntityFromNBT(data);
        hasHome = data.getBoolean("InfernoHasHome");
        landmarkInhabitant = data.getBoolean("InfernoLandmark");
        homeX = data.getDouble("InfernoHomeX");
        homeY = data.getDouble("InfernoHomeY");
        homeZ = data.getDouble("InfernoHomeZ");
        if (landmarkInhabitant) identifyLandmark();
        regenerationTicks = MathHelper.clamp_int(data.getInteger("InfernoRegeneration"), 0, 180);
        if (data.hasKey("InfernoSoulStyle"))
            setSoul(SOUL_STYLES[MathHelper.clamp_int(data.getInteger("InfernoSoulStyle"), 0, SOUL_STYLES.length - 1)],
                    data.getInteger("InfernoSoulFaction"));
        if (regenerationTicks > 0) action(REGENERATE);
    }

    public static final class Minos extends UnderworldCreature { public Minos(World world) { super(world, Kind.MINOS); } }
    public static final class Plutus extends UnderworldCreature { public Plutus(World world) { super(world, Kind.PLUTUS); } }
    public static final class FallenAngel extends UnderworldCreature { public FallenAngel(World world) { super(world, Kind.FALLEN_ANGEL); } }
    public static final class Alecto extends UnderworldCreature { public Alecto(World world) { super(world, Kind.ALECTO); } }
    public static final class Megaera extends UnderworldCreature { public Megaera(World world) { super(world, Kind.MEGAERA); } }
    public static final class Tisiphone extends UnderworldCreature { public Tisiphone(World world) { super(world, Kind.TISIPHONE); } }
    public static final class Medusa extends UnderworldCreature { public Medusa(World world) { super(world, Kind.MEDUSA); } }
    public static final class HeavenlyAngel extends UnderworldCreature { public HeavenlyAngel(World world) { super(world, Kind.HEAVENLY_ANGEL); } }
    public static final class Centaur extends UnderworldCreature { public Centaur(World world) { super(world, Kind.CENTAUR); } }
    public static final class Chiron extends UnderworldCreature { public Chiron(World world) { super(world, Kind.CHIRON); } }
    public static final class Nessus extends UnderworldCreature { public Nessus(World world) { super(world, Kind.NESSUS); } }
    public static final class Pholus extends UnderworldCreature { public Pholus(World world) { super(world, Kind.PHOLUS); } }
    public static final class Harpy extends UnderworldCreature { public Harpy(World world) { super(world, Kind.HARPY); } }
    public static final class LivingTree extends UnderworldCreature { public LivingTree(World world) { super(world, Kind.LIVING_TREE); } }
    public static final class Capaneus extends UnderworldCreature { public Capaneus(World world) { super(world, Kind.CAPANEUS); } }
    public static final class Geryon extends LargeCreature { public Geryon(World world) { super(world, Kind.GERYON); } }
    public static final class InfernalDemon extends UnderworldCreature { public InfernalDemon(World world) { super(world, Kind.INFERNAL_DEMON); } }
    public static final class Malebranche extends UnderworldCreature { public Malebranche(World world) { super(world, Kind.MALEBRANCHE); } }
    public static final class Malacoda extends UnderworldCreature { public Malacoda(World world) { super(world, Kind.MALACODA); } }
    public static final class InfernalSerpent extends UnderworldCreature { public InfernalSerpent(World world) { super(world, Kind.INFERNAL_SERPENT); } }
    public static final class Giant extends LargeCreature { public Giant(World world) { super(world, Kind.GIANT); } }
    public static final class Nimrod extends LargeCreature { public Nimrod(World world) { super(world, Kind.NIMROD); } }
    public static final class Ephialtes extends LargeCreature { public Ephialtes(World world) { super(world, Kind.EPHIALTES); } }
    public static final class Antaeus extends LargeCreature { public Antaeus(World world) { super(world, Kind.ANTAEUS); } }
    public static final class Lucifer extends LargeCreature { public Lucifer(World world) { super(world, Kind.LUCIFER); } }
    public static final class Soul extends UnderworldCreature { public Soul(World world) { super(world, Kind.CONDEMNED_SOUL); } }
    public static final class Judas extends UnderworldCreature { public Judas(World world) { super(world, Kind.JUDAS); } }
    public static final class Brutus extends UnderworldCreature { public Brutus(World world) { super(world, Kind.BRUTUS); } }
    public static final class Cassius extends UnderworldCreature { public Cassius(World world) { super(world, Kind.CASSIUS); } }
    public static final class StoneWeight extends UnderworldCreature { public StoneWeight(World world) { super(world, Kind.STONE_WEIGHT); } }
    public static final class Cerberus extends LargeCreature implements IBossDisplayData {
        public Cerberus(World world) { super(world, Kind.CERBERUS); }
    }

    public abstract static class LargeCreature extends UnderworldCreature implements IEntityMultiPart {
        private final EntityDragonPart[] parts;

        protected LargeCreature(World world, Kind kind) {
            super(world, kind);
            boolean multiHead = kind == Kind.LUCIFER || kind == Kind.CERBERUS;
            float headWidth = kind.width * (multiHead ? .33F : .52F);
            float headHeight = kind.height * .21F;
            EntityDragonPart head = new EntityDragonPart(this, "head", headWidth, headHeight);
            EntityDragonPart left = new EntityDragonPart(this, multiHead ? "leftHead" : "leftArm", headWidth, headHeight);
            EntityDragonPart right = new EntityDragonPart(this, multiHead ? "rightHead" : "rightArm", headWidth, headHeight);
            parts = new EntityDragonPart[] { head, left, right };
        }

        @Override public void onUpdate() {
            super.onUpdate();
            float angle = (float) Math.toRadians(renderYawOffset);
            double sideX = Math.cos(angle), sideZ = Math.sin(angle);
            boolean hound = kind() == Kind.CERBERUS;
            boolean triple = hound || kind() == Kind.LUCIFER;
            for (int i = 0; i < parts.length; ++i) {
                double side = i == 0 ? 0 : (i == 1 ? -1 : 1) * width * (triple ? .34 : .59);
                double depth = hound ? width * .53 : 0;
                double elevation = height * (i == 0 || triple ? .77 : .54);
                parts[i].setLocationAndAngles(posX + sideX * side - sideZ * depth, posY + elevation,
                        posZ + sideZ * side + sideX * depth, rotationYaw, rotationPitch);
            }
        }

        @Override public Entity[] getParts() { return parts; }
        @Override public World func_82194_d() { return worldObj; }
        @Override public boolean attackEntityFromPart(EntityDragonPart part, DamageSource source, float damage) {
            return part.entityDragonObj == this && attackEntityFrom(source, damage);
        }
    }
}

