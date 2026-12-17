package com.hbm.world.underworld;

import com.hbm.config.UnderworldConfig;
import com.hbm.extprop.HbmLivingProps;
import com.hbm.handler.disease.DiseaseManager;
import com.hbm.inventory.fluid.FluidContactHazards;
import com.hbm.lib.ModDamageSource;
import com.hbm.util.ArmorRegistry;
import com.hbm.util.ArmorRegistry.HazardClass;
import com.hbm.util.ArmorUtil;
import cpw.mods.fml.relauncher.ReflectionHelper;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.util.FoodStats;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.lang.reflect.Field;

/** Local weather and terrain contacts, evaluated only for active visitors and their nearby storm inhabitants. */
final class UnderworldHazards {
    private static final DamageSource COLD = new DamageSource(ModDamageSource.s_cryolator);
    private static final Field FOOD_EXHAUSTION = ReflectionHelper.findField(FoodStats.class, "foodExhaustionLevel", "field_75126_c");

    private UnderworldHazards() { }

    static String describe(UnderworldRegion region) {
        switch(region) {
            case LUST: return "hurricane";
            case GLUTTONY: return "freezing rain, hail, mud";
            case WRATH: return "deep, obstructed water";
            case HERESY: return "burning tombs, local heat";
            case VIOLENCE_OUTER: return "boiling blood";
            case VIOLENCE_INNER: return "fire rain, extreme heat";
            case BOLGIA_2: return "sewage, toxic gas";
            case BOLGIA_3: return "periodic fire";
            case BOLGIA_5: return "boiling pitch";
            case BOLGIA_7: return "serpent transformations, darkness";
            case BOLGIA_8: return "wandering flames";
            case BOLGIA_10: return UnderworldConfig.disease ? "environmental infection, contaminated pools" : "contaminated pools";
            case CAINA: case ANTENORA: case PTOLOMEA: case JUDECCA: return "freezing wind, darkness";
            case DIS: return "Medusa's gaze";
            default: return "none";
        }
    }

    static boolean sheltered(EntityLivingBase entity) {
        int x = MathHelper.floor_double(entity.posX);
        int y = MathHelper.floor_double(entity.boundingBox.maxY);
        int z = MathHelper.floor_double(entity.posZ);
        World world = entity.worldObj;
        if(!world.blockExists(x, y, z)) return true;
        for(int i = 0; i <= 6 && y + i < 255; ++i)
            if(world.getBlock(x, y + i, z).getMaterial().blocksMovement()) return true;
        return false;
    }

    static void wind(EntityLivingBase entity, UnderworldRegion region, boolean covered) {
        if(UnderworldConfig.windIntensity <= 0 || covered || entity.ridingEntity != null) return;
        float strength;
        switch(region) {
            case LUST: strength = 0.14F; break;
            case CAINA: strength = 0.028F; break;
            case ANTENORA: strength = 0.040F; break;
            case PTOLOMEA: strength = 0.055F; break;
            case JUDECCA: strength = 0.080F; break;
            default: return;
        }
        long ticks = entity.worldObj.getTotalWorldTime();
        double time = ticks * 0.012;
        double phase = windHeading(ticks, entity.posZ);
        strength *= UnderworldConfig.windIntensity * (0.68F + (float) Math.sin(time * 1.4) * 0.28F);
        if(!entity.onGround) strength *= 1.65F;
        double vx = Math.cos(phase) * strength, vz = Math.sin(phase) * strength;
        int x = MathHelper.floor_double(entity.posX + (entity.motionX + vx) * 3);
        int z = MathHelper.floor_double(entity.posZ + (entity.motionZ + vz) * 3);
        if(!entity.worldObj.blockExists(x, MathHelper.floor_double(entity.posY), z)) return;
        entity.addVelocity(vx, 0, vz);
        entity.velocityChanged = true;
    }

    static double windHeading(long ticks, double z) {
        double time = ticks * 0.012;
        return time + Math.sin(time / 3) * 2 + z * 0.006;
    }

    static void playerTick(EntityPlayerMP player) {
        if(player.capabilities.disableDamage) return;
        sustain(player);
        if(player.ridingEntity != null) return;
        UnderworldRegion region = UnderworldProgress.current(player);
        int tick = player.ticksExisted + player.getEntityId();
        if(tick % 40 == 0 && player.onGround && player.hurtResistantTime == 0 && player.getHealth() < player.getMaxHealth()
                && !player.isBurning() && !player.isInWater() && (atCheckpoint(player, region) || sheltered(player)))
            player.heal(1F);

        int interval = UnderworldConfig.hazardInterval;
        if(tick % interval != 0) return;
        World world = player.worldObj;
        int x = MathHelper.floor_double(player.posX), y = MathHelper.floor_double(player.boundingBox.minY);
        int z = MathHelper.floor_double(player.posZ);
        if(region == UnderworldRegion.LEGACY || !world.blockExists(x, y, z)) {
            HbmLivingProps.setTemperature(player, 0);
            return;
        }
        if(atCheckpoint(player, region)) {
            HbmLivingProps.setTemperature(player, 0);
            return;
        }
        boolean covered = sheltered(player);
        wind(player, region, covered);
        Block feet = world.getBlock(x, y, z);
        Block floor = world.getBlock(x, y - 1, z);
        boolean onRoad = Math.abs(z - UnderworldRegion.ROAD_Z) <= InfernoTerrain.ROAD_WIDTH
                && Math.abs(y - (UnderworldRegion.floorOfRoad(x) + 1)) <= 1;
        int temperature = 0;
        int statusTicks = interval + 22;
        switch(region) {
            case GLUTTONY:
                if(feet == WorldProviderUnderworld.mud || floor == WorldProviderUnderworld.mud) slow(player, statusTicks, 1);
                if(!covered && !onRoad) {
                    temperature = -1;
                    if(world.rand.nextInt(9) == 0) hurt(player, COLD, 0.75F);
                }
                break;
            case WRATH:
                if(player.isInWater()) slow(player, statusTicks, 1);
                break;
            case HERESY:
                if(feet == WorldProviderUnderworld.eternalFire || feet == Blocks.fire) hurt(player, DamageSource.inFire, 2);
                if(feet == WorldProviderUnderworld.eternalFire || floor == Blocks.netherrack && !covered) temperature = 1;
                break;
            case VIOLENCE_OUTER:
                if(feet == WorldProviderUnderworld.blood) {
                    temperature = 3;
                    scald(player, 145);
                }
                break;
            case VIOLENCE_INNER:
                if(!covered && !onRoad) {
                    temperature = 2;
                    if(world.rand.nextInt(5) == 0 && UnderworldConfig.environmentalDamage > 0)
                        HbmLivingProps.getData(player).fire = Math.max(HbmLivingProps.getData(player).fire, 25);
                }
                break;
            case BOLGIA_2:
                if(feet == WorldProviderUnderworld.sewage || y < region.arrival().posY - 4) {
                    if(ArmorRegistry.hasAllProtection(player, 3, HazardClass.GAS_LUNG)) ArmorUtil.damageGasMaskFilter(player, 1);
                    else {
                        if(UnderworldConfig.environmentalDamage > 0) player.addPotionEffect(new PotionEffect(Potion.poison.id, 55, 0, true));
                        slow(player, statusTicks, 0);
                    }
                }
                break;
            case BOLGIA_3:
                if(!covered && floor == Blocks.netherrack && world.rand.nextInt(10) == 0) hurt(player, DamageSource.inFire, 2);
                break;
            case BOLGIA_5:
                if(feet == WorldProviderUnderworld.pitch) {
                    temperature = 3;
                    slow(player, statusTicks, 2);
                    scald(player, 175);
                }
                break;
            case BOLGIA_7:
                if(UnderworldConfig.atmosphere && world.getBlockLightValue(x, y, z) < 3)
                    player.addPotionEffect(new PotionEffect(Potion.blindness.id, statusTicks, 0, true));
                break;
            case BOLGIA_8:
                if(feet == WorldProviderUnderworld.eternalFire || feet == Blocks.fire) {
                    temperature = 2;
                    hurt(player, DamageSource.inFire, 1);
                }
                break;
            case BOLGIA_10:
                if((feet == WorldProviderUnderworld.sewage || y < region.arrival().posY - 4)
                        && !ArmorRegistry.hasAllProtection(player, 3, HazardClass.GAS_LUNG))
                    DiseaseManager.infect(player, DiseaseManager.pathogen(UnderworldAffliction.ID), "falsifiers_pool", null);
                break;
            case CAINA: case ANTENORA: case PTOLOMEA: case JUDECCA:
                // Fog, particles and wind convey the cold while the pilgrim crosses the ice.
                HbmLivingProps.setTemperature(player, 0);
                return;
            default: break;
        }
        temperature(player, temperature, statusTicks);
    }

    private static void sustain(EntityPlayerMP player) {
        FoodStats food = player.getFoodStats();
        int missing = 20 - food.getFoodLevel();
        if(missing > 0) food.addStats(missing, 0F);
        try {
            FOOD_EXHAUSTION.setFloat(food, 0F);
        } catch(IllegalAccessException impossible) {
            throw new IllegalStateException("Cannot reset Underworld food exhaustion", impossible);
        }
    }

    private static boolean atCheckpoint(EntityPlayerMP player, UnderworldRegion region) {
        ChunkCoordinates checkpoint = region.arrival();
        return player.getDistanceSq(checkpoint.posX + .5, checkpoint.posY, checkpoint.posZ + .5) < 16;
    }

    private static void temperature(EntityPlayerMP player, int ambient, int ticks) {
        float severity = UnderworldConfig.temperatureSeverity;
        int previous = HbmLivingProps.getTemperature(player);
        if(severity <= 0 || ambient == 0) {
            if(previous != 0) HbmLivingProps.setTemperature(player, (int) (previous * 0.65F));
            return;
        }
        float insulation = 1;
        if(ambient < 0) {
            for(ItemStack armor : player.inventory.armorInventory)
                if(armor != null && armor.getItem() instanceof ItemArmor
                        && ((ItemArmor) armor.getItem()).getArmorMaterial() == ItemArmor.ArmorMaterial.CLOTH)
                    insulation *= 0.74F;
        } else if(player.isImmuneToFire() || player.isPotionActive(Potion.fireResistance)) {
            HbmLivingProps.setTemperature(player, 0);
            return;
        }
        HbmLivingProps.setTemperature(player, (int) (previous * 0.9F + ambient * 80 * severity * insulation));
        int exposure = HbmLivingProps.getTemperature(player);
        if(exposure < -600) slow(player, ticks, exposure < -1700 ? 1 : 0);
        if(player.getRNG().nextInt(4) != 0) return;
        if(HbmLivingProps.isFrozen(player) && exposure < -1250) hurt(player, COLD, Math.min(1.5F, -exposure * 0.0006F));
        if(HbmLivingProps.isBurning(player) && exposure > 1100) hurt(player, DamageSource.inFire, Math.min(2, exposure * 0.00085F));
    }

    private static void scald(EntityPlayerMP player, int temperature) {
        if(!player.isImmuneToFire() && !player.isPotionActive(Potion.fireResistance))
            hurt(player, FluidContactHazards.BOILING, FluidContactHazards.scalding(temperature));
    }

    private static void slow(EntityPlayerMP player, int duration, int amplifier) {
        player.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, duration, amplifier, true));
    }

    private static void hurt(EntityPlayerMP player, DamageSource source, float amount) {
        float damage = amount * UnderworldConfig.environmentalDamage;
        if(damage > 0) player.attackEntityFrom(source, damage);
    }
}
