package com.kuronami.instantworldentry;

import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod(Constants.MOD_ID)
public final class InstantWorldEntry {
    public InstantWorldEntry() {
        // Forge 47.2.30 does not read the mods.toml displayTest entry, so a
        // client-only mod must register the display test in code or a
        // dedicated server rejects it as an incompatible mod.
        ModLoadingContext.get().registerExtensionPoint(
                IExtensionPoint.DisplayTest.class, IExtensionPoint.DisplayTest.IGNORE_ALL_VERSION);
        InstantEntryConfig.load(FMLPaths.CONFIGDIR.get().resolve("instantworldentry.json"));
    }
}
