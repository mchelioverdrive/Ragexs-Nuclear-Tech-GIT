package com.hbm.tileentity.machine;

import static org.junit.Assert.*;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import org.junit.Test;

import com.hbm.blocks.machine.MachineWoodchipper;
import com.hbm.config.CommonConfig;
import com.hbm.config.WoodchipperConfig;
import com.hbm.entity.mob.EntityMoonCow;
import com.hbm.entity.mob.EntityPigeon;
import com.hbm.entity.mob.EntityRestaurantVillager;
import com.hbm.entity.mob.mythology.EntityGoldenRam;
import com.hbm.entity.mob.squirrel.EntitySquirrel;
import com.hbm.handler.restraint.RestraintState;

import cpw.mods.fml.common.Loader;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.*;
import net.minecraft.entity.passive.*;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.storage.ISaveHandler;
import net.minecraftforge.common.config.Configuration;

/** Native bounding boxes and hopper collision geometry, without a running server or render client. */
public class WoodchipperIntakeTest {
    @Test public void rosterHitboxesContactEveryRotatedHopper() throws Throwable { runOnServer("roster"); }
    @Test public void rejectsSideContactBlockedAndNonOperationalIntakes() throws Throwable { runOnServer("rejection"); }

    private static void runOnServer(String method) throws Throwable {
        Set<URL> urls = new LinkedHashSet<>();
        for(ClassLoader loader = WoodchipperIntakeTest.class.getClassLoader(); loader != null; loader = loader.getParent())
            if(loader instanceof URLClassLoader) Collections.addAll(urls, ((URLClassLoader)loader).getURLs());
        try(com.hbm.world.gen.structure.RecordingStructureWorldTest.ServerLoader loader =
                new com.hbm.world.gen.structure.RecordingStructureWorldTest.ServerLoader(urls.toArray(new URL[0]))) {
            Class<?> checks = loader.loadClass(Checks.class.getName());
            checks.getMethod("bootstrap").invoke(null);
            checks.getMethod(method).invoke(null);
        } catch(InvocationTargetException failure) { throw failure.getCause(); }
    }

    public static class Checks {
    public static void bootstrap() {
        Loader.injectData("7", "99", "40", "1614", "1.7.10", "9.05", new File("."), Collections.emptyList());
        Bootstrap.func_151354_b();
    }

    private static boolean canCapture(TileEntityWoodchipper tile, EntityLivingBase mob) throws Exception {
        Method method = TileEntityWoodchipper.class.getDeclaredMethod("canCapture", EntityLivingBase.class);
        method.setAccessible(true);
        return (Boolean) method.invoke(tile, mob);
    }

    private static EntityHorse horse(World world, int type) {
        EntityHorse horse = new EntityHorse(world);
        horse.setHorseType(type);
        return horse;
    }

    public static void roster() throws Exception {
        List<Function<World, EntityLivingBase>> adults = Arrays.asList(
                EntityCow::new, EntityPig::new, EntitySheep::new, EntityMooshroom::new, EntityChicken::new,
                EntityWolf::new, EntityOcelot::new, EntityBat::new, w -> horse(w, 0), w -> horse(w, 1), w -> horse(w, 2),
                EntityVillager::new,
                EntityZombie::new, EntitySkeleton::new, EntityPigZombie::new, EntityWitch::new, EntitySnowman::new,
                EntityPigeon::new, EntityMoonCow::new, EntitySquirrel::new, EntityGoldenRam::new, EntityRestaurantVillager::new);
        List<Function<World, EntityLivingBase>> roster = new ArrayList<>(adults);
        IntakeWorld sample = new IntakeWorld(0);
        for(Function<World, EntityLivingBase> factory : adults) if(factory.apply(sample) instanceof EntityAgeable) {
            roster.add(w -> { EntityAgeable baby = (EntityAgeable)factory.apply(w); baby.setGrowingAge(-24000); return baby; });
        }
        // Exercise direct drops at opposing rims and corners, for all four machine rotations.
        double[][] approaches = {{0.5,0.5}, {0.06,0.5}, {0.94,0.5}, {0.5,0.12}, {0.5,0.78}, {0.12,0.12}, {0.88,0.78}};
        for(int rotation = 0; rotation < 4; rotation++) {
            IntakeWorld world = new IntakeWorld(rotation);
            TileEntityWoodchipper tile = world.tile();
            AxisAlignedBB intake = MachineWoodchipper.intakeBounds(8,64,8,rotation);
            for(Function<World, EntityLivingBase> factory : roster) for(double height : new double[] {1.5,4,12}) {
                EntityLivingBase mob = factory.apply(world);
                for(double[] approach : approaches) {
                    double x = approach[0], z = approach[1];
                    for(int r = 0; r < rotation; r++) { double oldX = x; x = 1-z; z = oldX; }
                    mob.setPosition(8+x,64+height,8+z);
                    mob.moveEntity(0, -height, 0);
                    String label = mob.getClass().getSimpleName()+" child="+mob.isChild()+" rotation="+rotation+" height="+height+" offset="+x+","+z;
                    assertTrue(label, MachineWoodchipper.touchesIntake(intake,mob.boundingBox));
                    assertTrue(label, canCapture(tile,mob));
                    tile.position(mob);
                    assertEquals(label, 65D, mob.boundingBox.minY, 0.0001D);
                    assertTrue(label, world.func_147461_a(mob.boundingBox).isEmpty());
                }
            }
        }
        System.out.println("Woodchipper intake: " + roster.size() + " mob/age variants, " + (roster.size()*4*3*approaches.length) + " drop contacts");
    }

    public static void rejection() throws Exception {
        IntakeWorld world = new IntakeWorld(0);
        TileEntityWoodchipper tile = world.tile();
        EntityCow cow = new EntityCow(world);
        cow.setPosition(8.5,64,8.5); // Head intersects the top, but feet are beside/below the intake.
        assertFalse(canCapture(tile,cow));
        cow.setPosition(8.5,65.5,8.5); // Above the detection band.
        assertFalse(canCapture(tile,cow));
        cow.setPosition(8.5,65,8.5);
        assertTrue(canCapture(tile,cow));
        // Motion direction and speed must not matter once the actual feet reach the rim.
        cow.motionX = 0.7; cow.motionY = 0.4; cow.motionZ = -0.5;
        assertTrue(canCapture(tile,cow));
        tile.energyQuanta = 0;
        assertFalse(canCapture(tile,cow));
        assertFalse(tile.tryAutomaticIntake(cow));
        // Explicit restraint-based capture remains possible through the existing manual gate.
        RestraintState state = RestraintState.get(cow);
        state.cuffs = true;
        assertTrue(canCapture(tile,cow));
        state.cuffs = false;
        tile.energyQuanta = WoodchipperConfig.settings.energyPerTick;
        tile.active = true;
        assertFalse(canCapture(tile,cow));
        tile.active = false;
        tile.captive = UUID.randomUUID();
        assertFalse(canCapture(tile,cow));
        tile.captive = null;
        state.device = true; state.deviceToken = UUID.randomUUID();
        assertFalse(canCapture(tile,cow));
        state.device = false; state.deviceToken = null;
        world.blocked = true;
        assertFalse(canCapture(tile,cow));
        world.blocked = false;
        tile.locked = true;
        assertFalse(canCapture(tile,cow));
        tile.locked = false;
        Configuration disabled = new Configuration();
        disabled.get(CommonConfig.CATEGORY_MACHINES,"woodchipperEntityProcessing",true).set(false);
        WoodchipperConfig.Values original = WoodchipperConfig.settings;
        try {
            WoodchipperConfig.settings = new WoodchipperConfig.Values(disabled);
            assertFalse(canCapture(tile,cow));
            Configuration harmless = new Configuration();
            harmless.get(CommonConfig.CATEGORY_MACHINES,"woodchipperEntityDamage",6D).set(0D);
            WoodchipperConfig.settings = new WoodchipperConfig.Values(harmless);
            assertFalse(canCapture(tile,cow));
        } finally { WoodchipperConfig.settings = original; }
        EntityCreeper creeper = new EntityCreeper(world);
        creeper.setPosition(8.5,65,8.5);
        assertFalse(canCapture(tile,creeper));
        world.isRemote = true;
        assertFalse(canCapture(tile,cow));
    }

    private static final class IntakeWorld extends World {
        final MachineWoodchipper machine = new MachineWoodchipper();
        final int rotation;
        boolean blocked;
        IntakeWorld(int rotation) {
            super((ISaveHandler)Proxy.newProxyInstance(ISaveHandler.class.getClassLoader(),new Class<?>[]{ISaveHandler.class},
                    (proxy,method,args) -> null),"intake-test",
                    new WorldSettings(1,WorldSettings.GameType.SURVIVAL,false,false,WorldType.FLAT),new WorldProviderSurface(),new Profiler());
            this.rotation = rotation;
        }
        TileEntityWoodchipper tile() {
            TileEntityWoodchipper tile = new TileEntityWoodchipper();
            tile.setWorldObj(this); tile.xCoord=8; tile.yCoord=64; tile.zCoord=8;
            tile.energyQuanta=WoodchipperConfig.settings.energyPerTick;
            return tile;
        }
        @Override public Block getBlock(int x,int y,int z) {
            if(x==8 && z==8) {
                if(y==64) return machine;
                if(y==65 && blocked) return Blocks.stone;
            }
            return Blocks.air;
        }
        @Override public int getBlockMetadata(int x,int y,int z) { return rotation; }
        @Override public List getEntitiesWithinAABBExcludingEntity(Entity entity, AxisAlignedBB bounds) {
            return Collections.emptyList();
        }
        @Override public boolean func_147470_e(AxisAlignedBB bounds) { return false; }
        @Override public void playSoundAtEntity(Entity entity, String sound, float volume, float pitch) {}
        @Override protected IChunkProvider createChunkProvider() {
            return (IChunkProvider)Proxy.newProxyInstance(IChunkProvider.class.getClassLoader(),new Class<?>[]{IChunkProvider.class},
                    (proxy,method,args) -> method.getReturnType()==boolean.class ? true : null);
        }
        @Override protected int func_152379_p() { return 0; }
        @Override public Entity getEntityByID(int id) { return null; }
    }
    }
}
