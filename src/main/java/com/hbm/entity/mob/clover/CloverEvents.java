package com.hbm.entity.mob.clover;

import com.hbm.config.CloverConfig;
import com.hbm.explosion.ExplosionTerrainAccess;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;

public final class CloverEvents {
    @SubscribeEvent public void tick(TickEvent.WorldTickEvent event) {
        World w = event.world;
        if(w.isRemote || event.phase != TickEvent.Phase.END) return;
        Ledger ledger = Ledger.get(w);
        if(ledger.pending) {
            ledger.tickEmergence(w);
            return;
        }
        if(!CloverConfig.natural || !w.getGameRules().getGameRuleBooleanValue("doMobSpawning") || !CloverConfig.dimensions.contains(w.provider.dimensionId)
            || ledger.active != null || w.getTotalWorldTime()%1200L != 0L || w.playerEntities.isEmpty()
            || w.rand.nextInt(CloverConfig.emergenceChance) != 0) return;
        EntityPlayer player = (EntityPlayer)w.playerEntities.get(w.rand.nextInt(w.playerEntities.size()));
        if(!player.isEntityAlive() || player.capabilities.isCreativeMode) return;
        for(int i=0;i<8;i++) {
            double angle = w.rand.nextDouble()*Math.PI*2D;
            double distance = 64D+w.rand.nextInt(48);
            if(trigger(w,player.posX+Math.sin(angle)*distance,player.posZ+Math.cos(angle)*distance)) break;
        }
    }

    public static boolean trigger(World w,double x,double z) {
        Ledger ledger = Ledger.get(w);
        if(w.isRemote || ledger.pending || ledger.active != null || !loaded(w,x,z)) return false;
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z);
        BiomeGenBase biome = w.getBiomeGenForCoords(bx,bz);
        if(!BiomeDictionary.isBiomeOfType(biome,BiomeDictionary.Type.OCEAN)) return false;
        int surface = w.getHeightValue(bx,bz);
        if(surface < 8 || !w.getBlock(bx,surface-1,bz).getMaterial().isLiquid()) return false;
        ledger.x=x; ledger.y=Math.max(6,surface-18); ledger.z=z;
        ledger.pending=true; ledger.earliest=w.getTotalWorldTime()+180L;
        ledger.markDirty();
        w.playSoundEffect(x,surface,z,"hbm:clover.water",CloverConfig.soundVolume*9F,0.7F);
        return true;
    }

    static boolean loaded(World w,double x,double z) {
        return ExplosionTerrainAccess.loaded(w,MathHelper.floor_double(x)>>4,MathHelper.floor_double(z)>>4) != null;
    }

    public static void parasiteDied(World w,UUID owner,UUID parasite) {
        if(w.isRemote || owner == null) return;
        Ledger ledger = Ledger.get(w);
        Set<UUID> ids = ledger.parasites.get(owner);
        if(ids != null && ids.remove(parasite)) {
            if(ids.isEmpty()) ledger.parasites.remove(owner);
            ledger.markDirty();
        }
    }

    @SubscribeEvent public void explosion(ExplosionEvent.Detonate event) {
        if(event.world.isRemote) return;
        net.minecraft.world.Explosion blast=event.explosion;
        notifyDisturbance(event.world,blast.explosionX,blast.explosionY,blast.explosionZ,
            Math.min(0.6F,0.12F+blast.explosionSize/25F),true);
    }

    @SubscribeEvent public void loudSound(PlaySoundAtEntityEvent event) {
        if(event.entity.worldObj.isRemote || event.volume<1.5F || event.entity instanceof EntityClover
            || event.entity instanceof EntityCloverPart || event.entity instanceof EntityHumanScaleParasite) return;
        notifyDisturbance(event.entity.worldObj,event.entity.posX,event.entity.posY,event.entity.posZ,0.12F,false);
    }

    private static void notifyDisturbance(World world,double x,double y,double z,float strength,boolean explosion) {
        for(EntityClover boss:Ledger.get(world).loaded) {
            if(!boss.isDead && boss.getDistanceSq(x,y,z)<120D*120D) boss.hearDisturbance(x,z,strength,explosion);
        }
    }

    @SubscribeEvent public void unload(ChunkEvent.Unload event) {
        if(event.world.isRemote) return;
        for(java.util.List list : event.getChunk().entityLists) for(Object entity : list) {
            if(entity instanceof EntityClover) ((EntityClover)entity).unloadParts();
            if(entity instanceof EntityCloverPart) ((EntityCloverPart)entity).setDead();
        }
    }

    public static final class Ledger extends WorldSavedData {
        private static final String NAME = "rntCloverfield";
        private UUID active;
        private boolean pending;
        private double x,y,z;
        private long earliest, completed;
        private final Map<UUID,Set<UUID>> parasites = new HashMap<UUID,Set<UUID>>();
        private final Set<EntityClover> loaded = new HashSet<EntityClover>();
        private long budgetTick = Long.MIN_VALUE;
        private int spent;

        public Ledger() { super(NAME); }
        public Ledger(String name) { super(name); }
        public static Ledger get(World w) {
            Ledger data = (Ledger)w.perWorldStorage.loadData(Ledger.class,NAME);
            if(data == null) { data = new Ledger(); w.perWorldStorage.setData(NAME,data); }
            return data;
        }

        private void tickEmergence(World w) {
            if(!loaded(w,x,z)) return;
            long remaining=earliest-w.getTotalWorldTime();
            if(remaining>0) {
                if(remaining==100) w.playSoundEffect(x,y+18,z,"hbm:clover.distress",CloverConfig.soundVolume*14F,0.8F);
                return;
            }
            EntityClover boss=new EntityClover(w);
            boss.setLocationAndAngles(x,y,z,w.rand.nextFloat()*360F,0F);
            boss.setEventAssociated(true);
            active=boss.getUniqueID();
            pending=false;
            markDirty();
            if(!w.spawnEntityInWorld(boss)) { active=null; markDirty(); }
        }

        boolean accept(EntityClover boss) {
            return !boss.eventAssociated() || boss.getUniqueID().equals(active);
        }

        void track(EntityClover boss) { loaded.add(boss); }
        void untrack(EntityClover boss) { loaded.remove(boss); }

        void complete(UUID id) {
            if(id.equals(active)) { active=null; completed++; markDirty(); }
            if(parasites.remove(id)!=null) markDirty();
        }

        int population(UUID id) {
            Set<UUID> ids = parasites.get(id);
            return ids == null ? 0 : ids.size();
        }

        void addParasite(UUID owner,UUID parasite) {
            Set<UUID> ids = parasites.get(owner);
            if(ids == null) { ids=new HashSet<UUID>(); parasites.put(owner,ids); }
            if(ids.add(parasite)) markDirty();
        }

        boolean spend(long tick) {
            if(tick!=budgetTick) { budgetTick=tick; spent=0; }
            if(spent>=CloverConfig.blocksPerTick) return false;
            spent++; return true;
        }

        @Override public void readFromNBT(NBTTagCompound n) {
            active=uuid(n,"Active"); pending=n.getBoolean("Pending");
            x=n.getDouble("X"); y=n.getDouble("Y"); z=n.getDouble("Z");
            earliest=n.getLong("Earliest"); completed=n.getLong("Completed");
            parasites.clear();
            NBTTagList list=n.getTagList("Parasites",10);
            for(int i=0;i<list.tagCount();i++) {
                NBTTagCompound tag=list.getCompoundTagAt(i);
                UUID owner=uuid(tag,"Owner"), parasite=uuid(tag,"Parasite");
                if(owner!=null && parasite!=null) {
                    Set<UUID> ids=parasites.get(owner);
                    if(ids==null) { ids=new HashSet<UUID>(); parasites.put(owner,ids); }
                    ids.add(parasite);
                }
            }
        }

        @Override public void writeToNBT(NBTTagCompound n) {
            if(active!=null) n.setString("Active",active.toString());
            n.setBoolean("Pending",pending); n.setDouble("X",x); n.setDouble("Y",y); n.setDouble("Z",z);
            n.setLong("Earliest",earliest); n.setLong("Completed",completed);
            NBTTagList list=new NBTTagList();
            for(Map.Entry<UUID,Set<UUID>> entry:parasites.entrySet()) for(UUID id:entry.getValue()) {
                NBTTagCompound tag=new NBTTagCompound();
                tag.setString("Owner",entry.getKey().toString()); tag.setString("Parasite",id.toString()); list.appendTag(tag);
            }
            n.setTag("Parasites",list);
        }

        private static UUID uuid(NBTTagCompound n,String key) {
            try { return UUID.fromString(n.getString(key)); } catch(IllegalArgumentException ignored) { return null; }
        }
    }
}
