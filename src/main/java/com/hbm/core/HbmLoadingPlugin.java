package com.hbm.core;

import java.util.Map;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

@IFMLLoadingPlugin.MCVersion("1.7.10")
@IFMLLoadingPlugin.TransformerExclusions({"com.hbm.core"})
public final class HbmLoadingPlugin implements IFMLLoadingPlugin {

	@Override public String[] getASMTransformerClass() { return new String[] { HbmClassTransformer.class.getName(), WitherStormFearTransformer.class.getName(), GeminiCaptureTransformer.class.getName(), NaturalVillagerSpawnTransformer.class.getName(), RestraintTransformer.class.getName(), CocytusCameraTransformer.class.getName(), UnderworldFoodTransformer.class.getName(), UnderworldRestrictionTransformer.class.getName(), SeasonTransformer.class.getName(), RadiationChunkTransformer.class.getName() }; }
	@Override public String getModContainerClass() { return null; }
	@Override public String getSetupClass() { return null; }
	@Override public void injectData(Map<String, Object> data) { }
	@Override public String getAccessTransformerClass() { return null; }
}
