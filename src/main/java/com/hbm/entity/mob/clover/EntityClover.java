package com.hbm.entity.mob.clover;

import com.hbm.config.CloverConfig;
import com.hbm.entity.mob.clover.CloverPose.Joint;
import com.hbm.entity.mob.clover.CloverPose.Region;
import com.hbm.lib.ModDamageSource;
import com.hbm.packet.PacketDispatcher;
import com.hbm.packet.toclient.AuxParticlePacketNT;
import cpw.mods.fml.common.network.NetworkRegistry.TargetPoint;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

public final class EntityClover extends EntityLiving implements net.minecraft.entity.boss.IBossDisplayData {
    public enum Behavior { DORMANT, SWIMMING, EMERGING, EXPLORING, SEARCHING, FRIGHTENED, AGITATED, DEFENSIVE,
        ATTACKING, SCRATCHING, FEEDING, INJURED, STAGGERING, INCAPACITATED, RECOVERING, DYING }

    private static final Region[] REGIONS=Region.values();
    private static final int PIECES=3;
    private static final int[] ACTION_LENGTH={0,65,32,40,30,52,54};
    private final CloverPose pose=new CloverPose();
    private final AxisAlignedBB[] boxes=new AxisAlignedBB[REGIONS.length];
    private final EntityCloverPart[] parts=new EntityCloverPart[REGIONS.length*PIECES];
    private final AxisAlignedBB[] partBoxes=new AxisAlignedBB[parts.length];
    private final CloverTerrain terrain=new CloverTerrain(this);
    private final Set<Entity> damaged=new HashSet<Entity>();
    private Entity disturbance, lastDirect;
    private DamageSource lastSource;
    private long lastHitTick=Long.MIN_VALUE;
    private float injury, direction, phase, gait, clientPhase, previousClientPhase;
    private int quiet, choiceTimer, attackCooldown, shedCooldown, stuck;
    private int disturbanceTicks;
    private double disturbanceX,disturbanceZ;
    private boolean explosiveDisturbance;
    private boolean eventAssociated, permanent, checkedEvent;
    private double nextX,nextY,nextZ;
    private float nextYaw;
    private int interpolation;

    public EntityClover(World w) {
        super(w);
        setSize(2F,3F);
        noClip=true;
        ignoreFrustumCheck=true;
        isImmuneToFire=true;
        func_110163_bv();
        setHealth(getMaxHealth());
        for(int i=0;i<boxes.length;i++) boxes[i]=AxisAlignedBB.getBoundingBox(0,0,0,0,0,0);
        for(int i=0;i<partBoxes.length;i++) partBoxes[i]=AxisAlignedBB.getBoundingBox(0,0,0,0,0,0);
        direction=rand.nextFloat()*360F;
    }

    @Override protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20,(byte)Behavior.DORMANT.ordinal());
        dataWatcher.addObject(21,0);
        dataWatcher.addObject(22,(byte)0);
        dataWatcher.addObject(23,0);
        dataWatcher.addObject(24,0F);
        dataWatcher.addObject(25,0F);
        dataWatcher.addObject(26,0F);
        dataWatcher.addObject(27,CloverConfig.scale);
        dataWatcher.addObject(28,0F);
        dataWatcher.addObject(29,-1);
    }

    @Override protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(CloverConfig.health);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1D);
    }

    public float getCreatureScale() { return dataWatcher.getWatchableObjectFloat(27); }
    public int getBehavior() { return dataWatcher.getWatchableObjectByte(20); }
    public int getBehaviorAge() { return dataWatcher.getWatchableObjectInt(21); }
    public int getAction() { return dataWatcher.getWatchableObjectByte(22); }
    public int getActionAge() { return dataWatcher.getWatchableObjectInt(23); }
    public float getAgitation() { return dataWatcher.getWatchableObjectFloat(24); }
    public float getGaitAmount() { return dataWatcher.getWatchableObjectFloat(26); }
    public float getDeathStartDown() { return dataWatcher.getWatchableObjectFloat(28); }
    public int getHitRegion() { return dataWatcher.getWatchableObjectInt(29); }
    public float getGaitPhase(float partial) { return worldObj.isRemote ? previousClientPhase+(clientPhase-previousClientPhase)*partial : phase; }
    public boolean isPermanentlyDying() { return permanent || getBehavior()==Behavior.DYING.ordinal(); }
    public boolean eventAssociated() { return eventAssociated; }
    public void setEventAssociated(boolean value) { eventAssociated=value; }
    private Behavior behavior() { return Behavior.values()[getBehavior()]; }
    private void agitation(float value) { dataWatcher.updateObject(24,MathHelper.clamp_float(value,0F,1F)); }
    private void state(Behavior value) {
        if(behavior()==value) return;
        dataWatcher.updateObject(20,(byte)value.ordinal());
        dataWatcher.updateObject(21,0);
    }
    private void action(int value) {
        dataWatcher.updateObject(22,(byte)value);
        dataWatcher.updateObject(23,0);
        damaged.clear();
        if(value==1) cue("roar",Joint.HEAD,12F,0.85F);
    }

    @Override protected boolean canDespawn() { return false; }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean canBePushed() { return false; }
    @Override public AxisAlignedBB getBoundingBox() { return null; }
    @Override public boolean canBreatheUnderwater() { return true; }
    @Override public void fall(float distance) { }
    @Override public boolean isInRangeToRenderDist(double distanceSq) {
        double distance=CloverConfig.renderDistance+80D*getCreatureScale();
        return distanceSq<distance*distance;
    }
    @Override public void setPositionAndRotation2(double x,double y,double z,float yaw,float pitch,int ticks) {
        nextX=x; nextY=y; nextZ=z; nextYaw=yaw; interpolation=Math.max(1,ticks);
    }

    @Override public void onLivingUpdate() {
        if(worldObj.isRemote) {
            if(interpolation>0) {
                double steps=interpolation--;
                setPosition(posX+(nextX-posX)/steps,posY+(nextY-posY)/steps,posZ+(nextZ-posZ)/steps);
                rotationYaw+=MathHelper.wrapAngleTo180_float(nextYaw-rotationYaw)/steps;
            }
            previousClientPhase=clientPhase;
            clientPhase=dataWatcher.getWatchableObjectFloat(25);
            refreshPose();
            return;
        }
        if(!checkedEvent) {
            checkedEvent=true;
            if(!permanent && !CloverEvents.Ledger.get(worldObj).accept(this)) { setDead(); return; }
            CloverEvents.Ledger.get(worldObj).track(this);
            World.MAX_ENTITY_RADIUS=Math.max(World.MAX_ENTITY_RADIUS,16F*getCreatureScale());
            refreshPose();
        }
        dataWatcher.updateObject(21,getBehaviorAge()+1);
        if(getAction()!=0) dataWatcher.updateObject(23,getActionAge()+1);
        if(attackCooldown>0) attackCooldown--;
        if(shedCooldown>0) shedCooldown--;
        if(quiet<Integer.MAX_VALUE) quiet++;
        if(disturbanceTicks>0) disturbanceTicks--;
        if(quiet>100) agitation(getAgitation()-0.0012F);
        double startX=posX,startZ=posZ;
        if(permanent) {
            state(Behavior.DYING);
            if(getBehaviorAge()>=85) {
                super.setHealth(0F);
                super.onDeath(ModDamageSource.nuclearBlast);
                setDead(); return;
            }
        } else updateBehavior();
        double travelled=Math.hypot(posX-startX,posZ-startZ);
        float oldPhase=phase;
        phase+=(float)(travelled/(getCreatureScale()*3.5D));
        if(behavior()==Behavior.SWIMMING) phase+=0.05F;
        gait=MathHelper.clamp_float(gait+(travelled>0.015D?0.08F:-0.065F),0F,1F);
        dataWatcher.updateObject(25,phase);
        dataWatcher.updateObject(26,gait);
        refreshPose();
        maintainParts();
        if(!permanent) {
            tickAction();
            if(behavior()==Behavior.FEEDING && getBehaviorAge()>=35 && getBehaviorAge()<=60) {
                if(getBehaviorAge()==35) damaged.clear();
                contact(Region.LEFT_FEEDING_LOWER); contact(Region.RIGHT_FEEDING_LOWER);
            }
            if(behavior()!=Behavior.INCAPACITATED && behavior()!=Behavior.RECOVERING && behaviourCanMove()) {
                footfalls(oldPhase);
                if(CloverConfig.parasites && shedCooldown<=0 && rand.nextInt(180)==0) shed(1);
            }
        } else if(getBehaviorAge()==55) impact(Joint.CHEST,"death",2F);
        if(travelled>0.015D || getAction()!=0 || behavior()==Behavior.SCRATCHING || behavior()==Behavior.INCAPACITATED && getBehaviorAge()<38 || permanent) terrain.tick(pose);
    }

    private boolean behaviourCanMove() {
        return behavior()!=Behavior.DORMANT && behavior()!=Behavior.STAGGERING && behavior()!=Behavior.INJURED;
    }

    private void updateBehavior() {
        int age=getBehaviorAge();
        Behavior current=behavior();
        if(current==Behavior.INCAPACITATED) {
            if(age>=CloverConfig.incapacitationTicks) { state(Behavior.RECOVERING); cue("recovery",Joint.CHEST,7F,0.8F); }
            return;
        }
        if(current==Behavior.RECOVERING) {
            injury=Math.max(0F,injury-CloverConfig.incapacitationThreshold/90F);
            updateHealth();
            if(age>=90) { injury=0; updateHealth(); state(Behavior.FRIGHTENED); }
            return;
        }
        if(current==Behavior.STAGGERING && age<48 || current==Behavior.INJURED && age<25) return;
        if(quiet>60 && injury>0) { injury=Math.max(0F,injury-CloverConfig.recoveryRate); updateHealth(); }
        boolean water=waterAt(posX,posY+1,posZ);
        if(water) state(Behavior.SWIMMING);
        else if(current==Behavior.SWIMMING) { state(Behavior.EMERGING); impact(Joint.CHEST,"water",0.8F); }
        else if(current==Behavior.EMERGING && age<65) { steer(0.25D); return; }
        else if(current==Behavior.DORMANT && age<80) { if(age==20) cue("distress",Joint.HEAD,12F,0.8F); return; }
        else if(current==Behavior.SCRATCHING && age<100 || current==Behavior.FEEDING && age<90) {
            if(current==Behavior.SCRATCHING && age==35) { action(6); shed(3); impact(Joint.CHEST,"structure",0.9F); }
            return;
        } else if(current==Behavior.EMERGING || current==Behavior.DORMANT || current==Behavior.INJURED || current==Behavior.STAGGERING
            || current==Behavior.SCRATCHING || current==Behavior.FEEDING || current==Behavior.ATTACKING && getAction()==0) state(Behavior.EXPLORING);

        if(ticksExisted%30==0) investigate();
        if(disturbance!=null && (disturbance.isDead || disturbance.worldObj!=worldObj || getDistanceSqToEntity(disturbance)>150D*150D)) disturbance=null;
        boolean alarm=getAgitation()>0.35F;
        if(disturbance!=null && (alarm || disturbance instanceof IMob)) {
            if(!water && getAction()==0) state(injury>CloverConfig.incapacitationThreshold*0.65F?Behavior.FRIGHTENED:alarm?Behavior.AGITATED:Behavior.DEFENSIVE);
            boolean retreat=injury>CloverConfig.incapacitationThreshold*0.65F;
            direction=heading(disturbance.posX-posX,disturbance.posZ-posZ)+(retreat?180F:0F);
            if(!retreat && attackCooldown<=0 && getAction()==0 && getDistanceSqToEntity(disturbance)<Math.pow(48D*getCreatureScale(),2D)) {
                action(2+rand.nextInt(4)); attackCooldown=85;
                if(!water) state(Behavior.ATTACKING);
            }
        } else if(disturbanceTicks>0 && getAction()==0) {
            direction=heading(disturbanceX-posX,disturbanceZ-posZ)+(explosiveDisturbance?180F:0F);
            if(!water) state(explosiveDisturbance?Behavior.FRIGHTENED:Behavior.SEARCHING);
            if(getBehaviorAge()==1) cue(explosiveDisturbance?"distress":"search",Joint.HEAD,9F,0.85F);
        } else if(--choiceTimer<=0 && getAction()==0) {
            choiceTimer=120+rand.nextInt(240);
            if(water) findShore();
            else {
                direction+=rand.nextFloat()*160F-80F;
                int choice=rand.nextInt(10);
                if(choice<3) { state(Behavior.SEARCHING); cue("search",Joint.HEAD,11F,0.8F); action(1); }
                else if(choice==3) state(Behavior.FEEDING);
                else if(choice==4 && obstacleAhead()) state(Behavior.SCRATCHING);
                else { state(Behavior.EXPLORING); if(choice==5) cue("breathe",Joint.HEAD,5F,0.9F); }
            }
        }
        if(behavior()==Behavior.ATTACKING && getAction()!=0) return;
        if(behavior()==Behavior.SEARCHING && getBehaviorAge()<45) return;
        if(alarm && ticksExisted%200==0 && getAction()==0) { cue("agitated",Joint.HEAD,10F,0.85F); action(1); }
        steer(water?0.55D:alarm?0.82D:0.40D);
    }

    private void investigate() {
        if(disturbance!=null && quiet<200) return;
        disturbance=null;
        double range=70D*getCreatureScale(), best=range*range;
        List<Entity> list=worldObj.getEntitiesWithinAABBExcludingEntity(this,boundingBox.expand(range,48,range));
        for(Entity e:list) {
            if(!targetable(e)) continue;
            if(!(e instanceof EntityLivingBase) && e.riddenByEntity==null && !(e instanceof net.minecraft.entity.item.EntityMinecart)
                && !(e instanceof com.hbm.entity.train.EntityRailCarBase) && !(e instanceof net.minecraft.entity.item.EntityBoat)) continue;
            double d=getDistanceSqToEntity(e);
            if(d<best && (e instanceof IMob || Math.abs(e.motionX)+Math.abs(e.motionZ)>0.12D && rand.nextInt(4)==0)) { disturbance=e; best=d; }
        }
        if(disturbance instanceof IMob) agitation(getAgitation()+0.13F);
    }

    private boolean targetable(Entity e) {
        return e!=null && e!=this && !e.isDead && !(e instanceof EntityClover) && !(e instanceof EntityCloverPart)
            && !(e instanceof EntityHumanScaleParasite) && !(e instanceof EntityPlayer && ((EntityPlayer)e).capabilities.disableDamage);
    }

    private static float heading(double dx,double dz) { return (float)Math.toDegrees(Math.atan2(-dx,dz)); }
    private void findShore() {
        double best=Double.POSITIVE_INFINITY;
        for(int i=0;i<12;i++) {
            double angle=i*Math.PI/6D;
            for(int r=16;r<=128;r+=16) {
                double x=posX+Math.sin(angle)*r,z=posZ+Math.cos(angle)*r;
                if(!CloverEvents.loaded(worldObj,x,z)) break;
                int bx=MathHelper.floor_double(x),bz=MathHelper.floor_double(z),y=worldObj.getHeightValue(bx,bz);
                if(y>0 && !worldObj.getBlock(bx,y-1,bz).getMaterial().isLiquid()) {
                    if(r<best) { best=r; direction=heading(x-posX,z-posZ); }
                    break;
                }
            }
        }
        if(best==Double.POSITIVE_INFINITY) direction+=rand.nextFloat()*100F-50F;
    }

    private boolean waterAt(double x,double y,double z) {
        return y>=0 && y<256 && CloverEvents.loaded(worldObj,x,z) && worldObj.getBlock(MathHelper.floor_double(x),MathHelper.floor_double(y),MathHelper.floor_double(z)).getMaterial().isLiquid();
    }

    private boolean obstacleAhead() {
        double a=Math.toRadians(rotationYaw),x=posX-Math.sin(a)*8D,z=posZ+Math.cos(a)*8D;
        return CloverEvents.loaded(worldObj,x,z) && worldObj.getBlock(MathHelper.floor_double(x),MathHelper.floor_double(posY+5),MathHelper.floor_double(z)).getMaterial().blocksMovement();
    }

    private void steer(double speed) {
        rotationYaw+=MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(direction-rotationYaw),-2.1F,2.1F);
        renderYawOffset=rotationYaw;
        double a=Math.toRadians(rotationYaw),scale=getCreatureScale(),x=posX-Math.sin(a)*speed*scale,z=posZ+Math.cos(a)*speed*scale;
        if(!CloverEvents.loaded(worldObj,x,z)) { direction+=55F; return; }
        int bx=MathHelper.floor_double(x),bz=MathHelper.floor_double(z);
        double y=posY;
        if(behavior()==Behavior.SWIMMING) {
            int surface=worldObj.getHeightValue(bx,bz);
            boolean shore=surface>0 && !worldObj.getBlock(bx,surface-1,bz).getMaterial().isLiquid();
            double goal=shore?surface:Math.max(2,surface-12*scale);
            y+=MathHelper.clamp_double(goal-y,-0.4D,0.7D);
        } else {
            int base=MathHelper.floor_double(posY), top=Math.min(254,base+Math.max(2,(int)(5*scale)));
            int floor=-1;
            for(int by=top;by>=Math.max(1,base-12);by--) {
                if(worldObj.getBlock(bx,by,bz).getMaterial().blocksMovement() && !worldObj.getBlock(bx,by+1,bz).getMaterial().blocksMovement()) { floor=by+1; break; }
            }
            if(floor<0 && worldObj.getBlock(bx,Math.max(1,base),bz).getMaterial().blocksMovement()) { if(++stuck>20) { direction+=80F; stuck=0; } return; }
            if(floor>=0) y+=MathHelper.clamp_double(floor-y,-0.8D,0.8D);
            else y-=0.55D;
        }
        stuck=0;
        setPosition(x,MathHelper.clamp_double(y,1D,254D),z);
        onGround=behavior()!=Behavior.SWIMMING;
    }

    private void refreshPose() {
        pose.update(this,1F);
        for(int i=0;i<REGIONS.length;i++) {
            Region r=REGIONS[i]; double radius=r.radius*getCreatureScale();
            double ax=pose.worldX(this,r.start),ay=pose.worldY(this,r.start),az=pose.worldZ(this,r.start);
            double bx=pose.worldX(this,r.end),by=pose.worldY(this,r.end),bz=pose.worldZ(this,r.end);
            boxes[i].setBounds(Math.min(ax,bx)-radius,Math.min(ay,by)-radius,Math.min(az,bz)-radius,
                Math.max(ax,bx)+radius,Math.max(ay,by)+radius,Math.max(az,bz)+radius);
            int count=pieces(r);
            for(int j=0;j<count;j++) {
                double t0=(double)j/count,t1=(double)(j+1)/count;
                double x0=ax+(bx-ax)*t0,y0=ay+(by-ay)*t0,z0=az+(bz-az)*t0;
                double x1=ax+(bx-ax)*t1,y1=ay+(by-ay)*t1,z1=az+(bz-az)*t1;
                partBoxes[i*PIECES+j].setBounds(Math.min(x0,x1)-radius,Math.min(y0,y1)-radius,Math.min(z0,z1)-radius,
                    Math.max(x0,x1)+radius,Math.max(y0,y1)+radius,Math.max(z0,z1)+radius);
            }
        }
    }

    private static int pieces(Region region) {
        switch(region) {
            case LEFT_UPPER_ARM: case RIGHT_UPPER_ARM: case LEFT_LOWER_ARM: case RIGHT_LOWER_ARM:
            case LEFT_THIGH: case RIGHT_THIGH: case LEFT_LOWER_LEG: case RIGHT_LOWER_LEG: return 3;
            case CHEST: case ABDOMEN: case PELVIS: return 2;
            default: return 1;
        }
    }

    public AxisAlignedBB regionBox(int slot) { return partBoxes[MathHelper.clamp_int(slot,0,partBoxes.length-1)]; }
    static int regionForPart(int slot) { return MathHelper.clamp_int(slot/PIECES,0,REGIONS.length-1); }
    public CloverPose damagePose() { refreshPose(); return pose; }
    private void maintainParts() {
        for(int i=0;i<parts.length;i++) {
            if(i%PIECES>=pieces(REGIONS[i/PIECES])) continue;
            AxisAlignedBB box=partBoxes[i];
            boolean loaded=CloverEvents.loaded(worldObj,(box.minX+box.maxX)*0.5D,(box.minZ+box.maxZ)*0.5D);
            if(!loaded) { if(parts[i]!=null) { parts[i].setDead(); parts[i]=null; } continue; }
            if(parts[i]==null || parts[i].isDead) {
                EntityCloverPart part=new EntityCloverPart(worldObj); part.attach(this,i);
                if(worldObj.spawnEntityInWorld(part)) parts[i]=part;
            } else parts[i].follow();
        }
    }

    public void unloadParts() {
        for(int i=0;i<parts.length;i++) if(parts[i]!=null) { parts[i].setDead(); parts[i]=null; }
        if(!worldObj.isRemote) { CloverEvents.Ledger.get(worldObj).untrack(this); checkedEvent=false; }
    }

    /** A distant sound is an investigation stimulus; explosions provoke a stronger retreat response. */
    public void hearDisturbance(double x,double z,float strength,boolean explosion) {
        if(worldObj.isRemote || permanent || isDead || disturbanceTicks>100 && !explosion) return;
        disturbanceX=x; disturbanceZ=z; explosiveDisturbance=explosion;
        disturbanceTicks=explosion?180:120;
        agitation(getAgitation()+strength); quiet=0;
    }

    private void tickAction() {
        int act=getAction(),age=getActionAge();
        if(act==0) return;
        if(age>=ACTION_LENGTH[act]) { action(0); return; }
        if(act==1 && age==8) impact(Joint.HEAD,"",0.65F);
        if(act==2 && age==18) { contact(Region.LEFT_HAND); impact(Joint.LEFT_HAND,"step",1.5F); }
        if(act==3 && age>=10 && age<=26) { contact(Region.LEFT_HAND); contact(Region.LEFT_LOWER_ARM); if(age==18) impact(Joint.LEFT_HAND,"structure",1.2F); }
        if(act==4 && age>=9 && age<=20) contact(Region.HEAD);
        if(act==5 && age>=12 && age<=37) { for(Region r:REGIONS) if(r.name().startsWith("TAIL")) contact(r); if(age==25) impact(Joint.TAIL_4,"tail",1.2F); }
        if(act==6 && age==22) shed(3);
    }

    private void contact(Region r) {
        List<Entity> candidates=worldObj.getEntitiesWithinAABBExcludingEntity(this,boxes[r.ordinal()]);
        double ax=pose.worldX(this,r.start),ay=pose.worldY(this,r.start),az=pose.worldZ(this,r.start);
        double dx=pose.worldX(this,r.end)-ax,dy=pose.worldY(this,r.end)-ay,dz=pose.worldZ(this,r.end)-az;
        double len=dx*dx+dy*dy+dz*dz;
        for(Entity e:candidates) if(targetable(e) && (e instanceof EntityLivingBase || e.canBeCollidedWith())) {
            double ey=(e.boundingBox.minY+e.boundingBox.maxY)*0.5D;
            double t=len>0?MathHelper.clamp_double(((e.posX-ax)*dx+(ey-ay)*dy+(e.posZ-az)*dz)/len,0D,1D):0D;
            double px=e.posX-ax-dx*t,py=ey-ay-dy*t,pz=e.posZ-az-dz*t;
            double radius=r.radius*getCreatureScale()+Math.max(e.width,e.height)*0.5D;
            if(px*px+py*py+pz*pz>radius*radius || !damaged.add(e)) continue;
            e.attackEntityFrom(DamageSource.causeMobDamage(this),CloverConfig.damage);
            double vx=e.posX-posX,vz=e.posZ-posZ,d=Math.max(1D,Math.hypot(vx,vz));
            e.addVelocity(vx/d*1.2D,0.55D,vz/d*1.2D);
        }
    }

    private void footfalls(float oldPhase) {
        if(behavior()==Behavior.SWIMMING) { if(ticksExisted%60==0) cue("water",Joint.CHEST,7F,0.8F); return; }
        if(gait<0.25F) return;
        int[] joints={Joint.LEFT_HAND,Joint.RIGHT_HAND,Joint.LEFT_FOOT,Joint.RIGHT_FOOT};
        double[] offsets={0,Math.PI,Math.PI*0.83,Math.PI*1.83};
        for(int i=0;i<joints.length;i++) if(Math.floor((oldPhase+offsets[i]-Math.PI)/(Math.PI*2D))!=Math.floor((phase+offsets[i]-Math.PI)/(Math.PI*2D))) {
            damaged.clear();
            contact(i==0?Region.LEFT_HAND:i==1?Region.RIGHT_HAND:i==2?Region.LEFT_FOOT:Region.RIGHT_FOOT);
            impact(joints[i],"step",0.75F);
        }
    }

    private void cue(String sound,int joint,float volume,float pitch) {
        if(CloverConfig.soundVolume>0F) worldObj.playSoundEffect(pose.worldX(this,joint),pose.worldY(this,joint),pose.worldZ(this,joint),"hbm:clover."+sound,volume*CloverConfig.soundVolume,pitch);
    }
    private void impact(int joint,String sound,float intensity) {
        double x=pose.worldX(this,joint),y=pose.worldY(this,joint),z=pose.worldZ(this,joint);
        if(!sound.isEmpty()) cue(sound,joint,8F,0.85F);
        NBTTagCompound n=new NBTTagCompound(); n.setString("type","vanillaburst"); n.setString("mode","cloud"); n.setInteger("count",8); n.setDouble("motion",0.35D);
        n.setFloat("cloverShake",CloverConfig.cameraShake?intensity:0F);
        n.setBoolean("cloverImpact",true);
        if(sound.equals("water")) n.setString("mode","splash");
        else if(!sound.isEmpty() && !sound.equals("death")) { n.setString("mode","blockdust"); n.setInteger("block",net.minecraft.block.Block.getIdFromBlock(net.minecraft.init.Blocks.dirt)); }
        PacketDispatcher.wrapper.sendToAllAround(new AuxParticlePacketNT(n,x,y,z),new TargetPoint(dimension,x,y,z,145D));
    }

    private void shed(int count) {
        if(permanent || shedCooldown>0 || !CloverConfig.parasites) return;
        CloverEvents.Ledger ledger=CloverEvents.Ledger.get(worldObj);
        count=Math.min(count,CloverConfig.maxParasites-ledger.population(getUniqueID()));
        for(int i=0;i<count;i++) {
            int joint=i%2==0?Joint.LEFT_HAND:Joint.RIGHT_HAND;
            double x=pose.worldX(this,joint)+rand.nextDouble()*4-2,z=pose.worldZ(this,joint)+rand.nextDouble()*4-2;
            if(!CloverEvents.loaded(worldObj,x,z)) continue;
            EntityHumanScaleParasite parasite=new EntityHumanScaleParasite(worldObj); parasite.setClover(getUniqueID());
            parasite.setLocationAndAngles(x,Math.max(2,pose.worldY(this,joint)),z,rand.nextFloat()*360F,0F);
            if(worldObj.spawnEntityInWorld(parasite)) ledger.addParasite(getUniqueID(),parasite.getUniqueID());
        }
        shedCooldown=180;
    }

    @Override public boolean attackEntityFrom(DamageSource source,float amount) { return hit(-1,source,amount); }
    public boolean hit(int slot,DamageSource source,float amount) {
        if(worldObj.isRemote || permanent || isDead || isEntityInvulnerable() || !Float.isFinite(amount) || amount<=0F) return false;
        if(source==DamageSource.outOfWorld && posY<0) { setPosition(posX,2,posZ); return false; }
        long tick=worldObj.getTotalWorldTime(); Entity direct=source.getSourceOfDamage();
        if(tick==lastHitTick && (source==lastSource || direct!=null && direct==lastDirect || source.isExplosion() && lastSource.isExplosion() && source.getEntity()==lastSource.getEntity())) return false;
        if(ForgeHooks.onLivingAttack(this,source,amount)) return false;
        float accepted=ForgeHooks.onLivingHurt(this,source,amount);
        if(accepted<=0F) return false;
        lastHitTick=tick;lastDirect=direct;lastSource=source;
        return injure(accepted*(1F-CloverConfig.resistance),source.getEntity(),slot);
    }

    /** Only the authoritative immediate nuclear detonation pass calls this method. */
    public void nuclearExposure(double score,float damage) {
        if(worldObj.isRemote || permanent || isDead) return;
        if(score>=CloverConfig.nuclearThreshold) {
            float down=behavior()==Behavior.INCAPACITATED?MathHelper.clamp_float(getBehaviorAge()/36F,0F,1F):
                behavior()==Behavior.RECOVERING?1F-MathHelper.clamp_float(getBehaviorAge()/90F,0F,1F):0F;
            dataWatcher.updateObject(28,down*down*(3F-2F*down));
            permanent=true; state(Behavior.DYING); action(0); gait=0;
            CloverEvents.Ledger.get(worldObj).complete(getUniqueID());
            cue("death",Joint.CHEST,12F,0.7F);
        } else if(damage>0 || score>0) injure(Math.min(CloverConfig.incapacitationThreshold,damage+(float)Math.sqrt(score)),null,-1);
    }

    private boolean injure(float amount,Entity actor,int region) {
        quiet=0; agitation(getAgitation()+Math.min(0.4F,0.035F+amount/200F));
        dataWatcher.updateObject(29,region);
        if(targetable(actor)) disturbance=actor;
        if(behavior()==Behavior.INCAPACITATED) return true;
        float previous=injury;
        injury=Math.min(CloverConfig.incapacitationThreshold,injury+amount);
        updateHealth();
        if(injury>=CloverConfig.incapacitationThreshold) {
            state(Behavior.INCAPACITATED); action(0); impact(Joint.CHEST,"incapacitated",1.6F);
        } else if(amount>=18F) { state(Behavior.STAGGERING); action(0); cue("hurt",Joint.HEAD,8F,0.8F); shed(2); }
        else if(amount>=3F && previous+3F<injury && behavior()!=Behavior.STAGGERING) { state(Behavior.INJURED); cue("hurt",Joint.HEAD,6F,1F); }
        hurtTime=8; worldObj.setEntityState(this,(byte)2);
        return true;
    }

    private void updateHealth() { super.setHealth(Math.max(1F,getMaxHealth()*(1F-injury/CloverConfig.incapacitationThreshold))); }
    @Override public void setHealth(float health) {
        if(checkedEvent && !worldObj.isRemote && !permanent && health<getHealth()) {
            injure((getHealth()-health)*(1F-CloverConfig.resistance),null,-1);
            return;
        }
        super.setHealth(!permanent && health<1F?1F:health);
    }
    @Override protected String getHurtSound() { return null; }
    @Override protected String getDeathSound() { return null; }
    @Override public void onDeath(DamageSource source) { if(permanent) super.onDeath(source); }
    @Override public void setDead() {
        if(!isDead && !worldObj.isRemote) { unloadParts(); CloverEvents.Ledger.get(worldObj).complete(getUniqueID()); }
        super.setDead();
    }

    @Override public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setInteger("Behavior",getBehavior()); n.setInteger("BehaviorAge",getBehaviorAge()); n.setInteger("Action",getAction()); n.setInteger("ActionAge",getActionAge());
        n.setFloat("Agitation",getAgitation()); n.setFloat("Injury",injury); n.setFloat("Direction",direction); n.setFloat("Phase",phase); n.setFloat("Gait",gait); n.setFloat("Scale",getCreatureScale());
        n.setInteger("Quiet",quiet); n.setInteger("Choice",choiceTimer); n.setInteger("AttackCooldown",attackCooldown); n.setInteger("ShedCooldown",shedCooldown);
        n.setBoolean("EventAssociated",eventAssociated); n.setBoolean("PermanentDeath",permanent);
        n.setInteger("DisturbanceTicks",disturbanceTicks); n.setDouble("DisturbanceX",disturbanceX); n.setDouble("DisturbanceZ",disturbanceZ); n.setBoolean("ExplosiveDisturbance",explosiveDisturbance);
        n.setFloat("DeathStartDown",getDeathStartDown()); n.setInteger("HitRegion",getHitRegion());
    }
    @Override public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        permanent=n.getBoolean("PermanentDeath"); eventAssociated=n.getBoolean("EventAssociated");
        dataWatcher.updateObject(20,(byte)MathHelper.clamp_int(n.getInteger("Behavior"),0,Behavior.values().length-1));
        dataWatcher.updateObject(21,Math.max(0,n.getInteger("BehaviorAge")));
        dataWatcher.updateObject(22,(byte)MathHelper.clamp_int(n.getInteger("Action"),0,ACTION_LENGTH.length-1));
        dataWatcher.updateObject(23,Math.max(0,n.getInteger("ActionAge")));
        agitation(n.getFloat("Agitation")); injury=MathHelper.clamp_float(n.getFloat("Injury"),0,CloverConfig.incapacitationThreshold);
        direction=n.getFloat("Direction"); phase=n.getFloat("Phase"); gait=n.getFloat("Gait");
        dataWatcher.updateObject(25,phase); dataWatcher.updateObject(26,gait);
        if(n.hasKey("Scale")) dataWatcher.updateObject(27,MathHelper.clamp_float(n.getFloat("Scale"),0.15F,1.5F));
        dataWatcher.updateObject(28,MathHelper.clamp_float(n.getFloat("DeathStartDown"),0F,1F));
        dataWatcher.updateObject(29,n.hasKey("HitRegion")?n.getInteger("HitRegion"):-1);
        quiet=n.getInteger("Quiet"); choiceTimer=n.getInteger("Choice"); attackCooldown=n.getInteger("AttackCooldown"); shedCooldown=n.getInteger("ShedCooldown");
        disturbanceTicks=Math.max(0,n.getInteger("DisturbanceTicks")); disturbanceX=n.getDouble("DisturbanceX"); disturbanceZ=n.getDouble("DisturbanceZ"); explosiveDisturbance=n.getBoolean("ExplosiveDisturbance");
        if(permanent) state(Behavior.DYING); else updateHealth();
    }
}
