package com.chronoflux;

import com.chronoflux.behavior.BehaviorEvents;
import com.chronoflux.command.ChronoFluxCommand;
import com.chronoflux.config.ConfigManager;
import com.chronoflux.net.ConfigServerNetworking;
import com.chronoflux.net.SpeedStatePayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Mod entrypoint. */
public final class ChronoFlux implements ModInitializer {
    public static final String MOD_ID = "chronoflux";
    public static final Logger LOGGER = LoggerFactory.getLogger("ChronoFlux 时序流");

    private static ConfigManager configManager;
    private static ChronoFluxRuntime runtime;

    @Override
    public void onInitialize() {
        configManager = new ConfigManager(
            FabricLoader.getInstance().getConfigDir().resolve("chronoflux.json"), LOGGER);
        configManager.loadOrCreate();

        runtime = new ChronoFluxRuntime(configManager);
        ChronoFluxHooks.install(runtime);

        SpeedStatePayload.registerType();
        ConfigServerNetworking.registerTypes();
        ConfigServerNetworking.registerReceivers();
        BehaviorEvents.register(runtime);

        ServerLifecycleEvents.SERVER_STARTED.register(runtime::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(runtime::onServerStopping);
        ServerTickEvents.END_SERVER_TICK.register(runtime::onEndServerTick);
        CommandRegistrationCallback.EVENT.register(ChronoFluxCommand::register);

        LOGGER.info("[ChronoFlux 时序流] Ready (config: {})", configManager.path().toAbsolutePath());
    }

    public static ChronoFluxRuntime runtime() {
        return runtime;
    }

    public static ConfigManager configManager() {
        return configManager;
    }
}
