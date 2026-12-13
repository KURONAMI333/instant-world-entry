package com.kuronami.instantworldentry;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;

@Mod(value = Constants.MOD_ID, dist = Dist.CLIENT)
public final class InstantWorldEntry {
    public InstantWorldEntry() {
        InstantEntryConfig.load(FMLPaths.CONFIGDIR.get().resolve("instantworldentry.json"));
    }
}
