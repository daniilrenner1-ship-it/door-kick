package com.legkick;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

@Mod(LegKick.ID)
public class LegKick {
    public static final String ID = "legkick";

    public LegKick() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);
        Net.register();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SettingsScreen.register());
    }
}
