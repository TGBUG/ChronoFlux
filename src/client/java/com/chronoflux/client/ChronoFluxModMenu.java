package com.chronoflux.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Optional Mod Menu integration; only loaded when Mod Menu is installed. */
public final class ChronoFluxModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ChronoFluxConfigScreens::open;
    }
}
