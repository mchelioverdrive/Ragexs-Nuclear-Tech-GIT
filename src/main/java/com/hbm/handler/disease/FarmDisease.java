package com.hbm.handler.disease;

import java.util.ArrayList;
import java.util.List;

import com.hbm.items.ModItems;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.util.FakePlayer;

/** Block-triggered gameplay illnesses with a finite course and one possible secondary case. */
public final class FarmDisease implements Pathogen {
	private static final String CATEGORY = "entities.farmdiseases";
	private static final String CONTACT = "farm_contact";
	private static final String INCUBATION = "INCUBATION";
	private static final String SYMPTOMATIC = "SYMPTOMATIC";
	private static final String SEVERE = "SEVERE";
	private static final String RECOVERED = "RECOVERED";
	static final int EXPOSURE_INTERVAL = 400;
	private static final double CONTACT_RANGE = 2.5D;

	public enum Care {
		SALVE, TONIC;

		public Item item() { return this == SALVE ? ModItems.parasite_salve : ModItems.field_tonic; }
	}

	private enum Hosts { HERD, GRAZERS, PEOPLE, POULTRY }

	private static final FarmDisease[] DISEASES = {
		new FarmDisease("screwworm", Hosts.HERD, Blocks.soul_sand, Care.SALVE, Potion.moveSlowdown, "crit"),
		new FarmDisease("botfly", Hosts.GRAZERS, Blocks.hay_block, Care.SALVE, Potion.moveSlowdown, "largesmoke"),
		new FarmDisease("bubonic_plague", Hosts.PEOPLE, Blocks.lit_redstone_lamp, Care.TONIC, Potion.weakness, "spell"),
		new FarmDisease("anthrax", Hosts.HERD, Blocks.coal_block, Care.TONIC, Potion.moveSlowdown, "smoke"),
		new FarmDisease("hoof_rot", Hosts.GRAZERS, Blocks.clay, Care.SALVE, Potion.moveSlowdown, "splash"),
		new FarmDisease("coccidiosis", Hosts.POULTRY, Blocks.melon_block, Care.TONIC, Potion.moveSlowdown, "cloud")
	};
	private static boolean enabled = true;
	private static int immunityTicks = 12000;

	private final String id;
	private final Hosts hosts;
	private final Block surface;
	private final Care care;
	private final Potion symptom;
	private final String particle;
	private boolean profileEnabled = true;
	private int exposurePercent = 2;
	private int contactPercent = 20;
	private int incubationTicks = 1200;
	private int symptomaticTicks = 2400;
	private int severeTicks = 1200;

	private FarmDisease(String id, Hosts hosts, Block surface, Care care, Potion symptom, String particle) {
		this.id = id;
		this.hosts = hosts;
		this.surface = surface;
		this.care = care;
		this.symptom = symptom;
		this.particle = particle;
	}

	static void registerAll() {
		for(FarmDisease disease : DISEASES) DiseaseManager.register(disease);
	}

	public static List<String> ids() {
		List<String> ids = new ArrayList<>(DISEASES.length);
		for(FarmDisease disease : DISEASES) ids.add(disease.id);
		return ids;
	}

	public static void loadFromConfig(Configuration config) {
		config.setCategoryComment(CATEGORY, "Fictional farm illnesses. Restart to apply changes.");
		enabled = config.getBoolean("enabled", CATEGORY, true, "Enable farm illness exposure, contact and symptoms.");
		immunityTicks = 20 * config.getInt("immunitySeconds", CATEGORY, 600, 1, 86400,
				"Duration of immunity to the same illness after recovery or treatment.");
		for(FarmDisease disease : DISEASES) {
			String category = CATEGORY + "." + disease.id;
			disease.profileEnabled = config.getBoolean("enabled", category, true, "Enable this illness.");
			disease.exposurePercent = config.getInt("exposurePercent", category, 2, 0, 100,
					"Chance per 20 seconds for an eligible host standing on its exposure block.");
			disease.contactPercent = config.getInt("contactPercent", category, 20, 0, 100,
					"Chance of a single contact attempt during a primary case.");
			disease.incubationTicks = 20 * config.getInt("incubationSeconds", category, 60, 1, 86400, "Time before symptoms.");
			disease.symptomaticTicks = 20 * config.getInt("symptomaticSeconds", category, 120, 1, 86400, "Time with mild symptoms.");
			disease.severeTicks = 20 * config.getInt("severeSeconds", category, 60, 1, 86400, "Time with stronger symptoms before recovery.");
		}
	}

	@Override public String id() { return id; }
	@Override public boolean enabled() { return enabled && profileEnabled; }
	@Override public boolean needsHostTicks() { return false; }

	@Override public boolean supports(EntityLivingBase host) {
		switch(hosts) {
		case PEOPLE:
			return host instanceof EntityVillager
					|| host instanceof EntityPlayer && !((EntityPlayer) host).capabilities.disableDamage
							&& !((EntityPlayer) host).capabilities.isCreativeMode;
		case POULTRY: return host instanceof EntityChicken;
		case HERD:
			if(host instanceof EntityPig) return true;
			// Other herd animals share the grazer rules.
		case GRAZERS:
			return host instanceof EntityCow || host instanceof EntitySheep
					|| host instanceof EntityHorse && ((EntityHorse) host).getHorseType() < 3;
		default: return false;
		}
	}

	@Override public boolean canInfect(EntityLivingBase host) {
		if(!enabled() || !supports(host) || host.worldObj.provider.dimensionId != 0) return false;
		DiseaseHost data = DiseaseHost.get(host);
		if(data.infections.containsKey(id)) return false;
		long now = DiseaseManager.now(host);
		for(FarmDisease disease : DISEASES) {
			Infection other = data.infections.get(disease.id);
			if(other != null && other.details.getLong("recoverAt") > now) return false;
		}
		return true;
	}

	static void checkSurface(EntityLivingBase host) {
		if(!enabled || !host.onGround || host.worldObj.provider.dimensionId != 0 || !isFarmHost(host)) return;
		int x = MathHelper.floor_double(host.posX);
		int y = MathHelper.floor_double(host.boundingBox.minY - 0.01D);
		int z = MathHelper.floor_double(host.posZ);
		if(!host.worldObj.blockExists(x, y, z)) return;
		Block below = host.worldObj.getBlock(x, y, z);
		for(FarmDisease disease : DISEASES) {
			if(below != disease.surface) continue;
			if(disease.canInfect(host) && roll(host, disease.exposurePercent))
				DiseaseManager.infect(host, disease, "farm_surface", Block.blockRegistry.getNameForObject(below));
			return;
		}
	}

	public static boolean isFarmHost(EntityLivingBase host) {
		if(host instanceof EntityPlayer) return true; // Aiming treatment at an immune player still consumes the interaction.
		for(FarmDisease disease : DISEASES) if(disease.supports(host)) return true;
		return false;
	}

	private static boolean roll(EntityLivingBase host, int percent) {
		return percent > 0 && host.getRNG().nextInt(100) < percent;
	}

	@Override public Infection establish(EntityLivingBase host, String source, String sourceHost, long now) {
		NBTTagCompound details = new NBTTagCompound();
		long symptomaticAt = now + incubationTicks;
		long severeAt = symptomaticAt + symptomaticTicks;
		long recoverAt = severeAt + severeTicks;
		details.setLong("symptomaticAt", symptomaticAt);
		details.setLong("severeAt", severeAt);
		details.setLong("recoverAt", recoverAt);
		details.setLong("immuneUntil", recoverAt + immunityTicks);
		details.setBoolean("contactUsed", CONTACT.equals(source));
		return new Infection(id, source, sourceHost, now, INCUBATION, "farm", details);
	}

	@Override public void progress(EntityLivingBase host, Infection infection, long now) {
		if(RECOVERED.equals(infection.stage)) return;
		NBTTagCompound details = infection.details;
		if(now >= details.getLong("recoverAt")) infection.stage = RECOVERED;
		else if(now >= details.getLong("severeAt")) infection.stage = SEVERE;
		else if(now >= details.getLong("symptomaticAt")) infection.stage = SYMPTOMATIC;
	}

	@Override public boolean finished(Infection infection, long now) {
		return RECOVERED.equals(infection.stage) && now >= infection.details.getLong("immuneUntil");
	}

	@Override public void update(EntityLivingBase host, Infection infection, long now) {
		boolean severe = SEVERE.equals(infection.stage);
		if(!severe && !SYMPTOMATIC.equals(infection.stage)) return;
		if(host instanceof EntityPlayer && !infection.details.getBoolean("symptomsNotified")) {
			infection.details.setBoolean("symptomsNotified", true);
			notifyPlayer((EntityPlayer) host, "disease.farm.symptoms", new ChatComponentTranslation("disease.farm." + id));
		}
		int phase = host.ticksExisted + host.getEntityId();
		// Botfly irritation comes in brief bouts, while the other ailments renew their effects.
		if(!"botfly".equals(id) || phase % (severe ? 40 : 80) == 0) applySymptom(host, symptom, severe ? 1 : 0);
		if(severe && symptom != Potion.moveSlowdown) applySymptom(host, Potion.moveSlowdown, 0);
		if(phase % 200 == 0 && host.worldObj instanceof WorldServer)
			((WorldServer) host.worldObj).func_147487_a(particle, host.posX, host.boundingBox.minY + host.height * 0.6D, host.posZ,
					severe ? 4 : 2, host.width * 0.25D, 0.1D, host.width * 0.25D, 0.02D);
		if(host.worldObj.provider.dimensionId == 0 && !infection.details.getBoolean("contactUsed")) {
			infection.details.setBoolean("contactUsed", true);
			if(roll(host, contactPercent)) passContact(host);
		}
	}

	private static void applySymptom(EntityLivingBase host, Potion potion, int amplifier) {
		PotionEffect current = host.getActivePotionEffect(potion);
		if(current == null || current.getAmplifier() <= amplifier && current.getDuration() <= 25)
			host.addPotionEffect(new PotionEffect(potion.id, 25, amplifier));
	}

	private void passContact(EntityLivingBase host) {
		EntityLivingBase nearest = null;
		double maxDistance = CONTACT_RANGE * CONTACT_RANGE;
		for(Object entry : host.worldObj.getEntitiesWithinAABB(EntityLivingBase.class,
				host.boundingBox.expand(CONTACT_RANGE, CONTACT_RANGE, CONTACT_RANGE))) {
			EntityLivingBase target = (EntityLivingBase) entry;
			double distance = host.getDistanceSqToEntity(target);
			if(target == host || !target.isEntityAlive() || distance > maxDistance || !canInfect(target)) continue;
			nearest = target;
			maxDistance = distance;
		}
		if(nearest != null && RabiesBehavior.chunksLoaded(host, Math.min(host.posX, nearest.posX), Math.min(host.posZ, nearest.posZ),
				Math.max(host.posX, nearest.posX), Math.max(host.posZ, nearest.posZ)) && host.canEntityBeSeen(nearest))
			DiseaseManager.infect(nearest, this, CONTACT, host.getUniqueID().toString());
	}

	public static boolean treat(EntityLivingBase target, EntityPlayer user, Care care) {
		if(target.worldObj.isRemote || !target.isEntityAlive()) return false;
		DiseaseHost data = DiseaseHost.get(target);
		long now = DiseaseManager.now(target);
		for(FarmDisease disease : DISEASES) {
			Infection infection = data.infections.get(disease.id);
			if(infection == null || !disease.enabled() || !disease.supports(target)) continue;
			disease.progress(target, infection, now);
			if(RECOVERED.equals(infection.stage)) continue;
			ChatComponentTranslation name = new ChatComponentTranslation("disease.farm." + disease.id);
			if(disease.care != care) {
				notifyPlayer(user, "disease.farm.wrong_treatment", name,
						new ChatComponentTranslation(disease.care.item().getUnlocalizedName() + ".name"));
				return false;
			}
			long immunity = infection.details.getLong("immuneUntil") - infection.details.getLong("recoverAt");
			infection.details.setLong("recoverAt", now);
			infection.details.setLong("immuneUntil", now + immunity);
			infection.stage = RECOVERED;
			notifyPlayer(user, "disease.farm.treated", name);
			return true;
		}
		notifyPlayer(user, "disease.farm.no_illness");
		return false;
	}

	private static void notifyPlayer(EntityPlayer player, String key, Object... arguments) {
		if(!(player instanceof FakePlayer)) player.addChatMessage(new ChatComponentTranslation(key, arguments));
	}

	public String describe(EntityLivingBase host, Infection infection) {
		long now = DiseaseManager.now(host);
		boolean active = enabled() && supports(host);
		if(active) progress(host, infection, now);
		return id + ": " + infection.stage + ", enabledForHost=" + active
				+ ", ticksUntilRecovery=" + Math.max(0L, infection.details.getLong("recoverAt") - now)
				+ ", ticksUntilImmunityExpires=" + Math.max(0L, infection.details.getLong("immuneUntil") - now)
				+ ", source=" + infection.source + " (" + infection.sourceHost + ")";
	}

	@Override public void removeEffects(EntityLivingBase host) { } // Brief native effects expire on their own.
	@Override public boolean infectious(Infection infection) { return false; } // No native bite route.
	@Override public double biteProbability(EntityLivingBase source, EntityLivingBase target) { return 0D; }
}
