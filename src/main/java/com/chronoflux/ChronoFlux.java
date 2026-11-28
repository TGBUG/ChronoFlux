package com.chronoflux;

import com.chronoflux.behavior.BehaviorEvents;
import com.chronoflux.command.ChronoFluxCommand;
import com.chronoflux.config.ConfigManager;
import com.chronoflux.net.ConfigServerNetworking;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** NeoForge entrypoint. */
@Mod(ChronoFlux.MOD_ID)
public final class ChronoFlux {
    public static final String MOD_ID = "chronoflux";
    public static final Logger LOGGER = LoggerFactory.getLogger("ChronoFlux 时序流");

    private static ConfigManager configManager;
    private static ChronoFluxRuntime runtime;

    public ChronoFlux(IEventBus modEventBus, ModContainer container) {
        configManager = new ConfigManager(
            FMLPaths.CONFIGDIR.get().resolve("chronoflux.json"), LOGGER);
        configManager.loadOrCreate();

        runtime = new ChronoFluxRuntime(configManager);
        ChronoFluxHooks.install(runtime);

        modEventBus.addListener(ConfigServerNetworking::register);
        BehaviorEvents.register(NeoForge.EVENT_BUS, runtime);

        NeoForge.EVENT_BUS.addListener(this::onServerStarted);
        NeoForge.EVENT_BUS.addListener(this::onServerStopping);
        NeoForge.EVENT_BUS.addListener(this::onServerTick);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            com.chronoflux.client.ChronoFluxClient.init(modEventBus, container);
        }

        LOGGER.info("[ChronoFlux 时序流] Ready (config: {})", configManager.path().toAbsolutePath());
    }

    private void onServerStarted(ServerStartedEvent event) {
        runtime.onServerStarted(event.getServer());
    }

    private void onServerStopping(ServerStoppingEvent event) {
        runtime.onServerStopping(event.getServer());
    }

    private void onServerTick(ServerTickEvent.Post event) {
        runtime.onEndServerTick(event.getServer());
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        ChronoFluxCommand.register(event.getDispatcher(), event.getBuildContext(), event.getCommandSelection());
    }

    public static ChronoFluxRuntime runtime() {
        return runtime;
    }

    public static ConfigManager configManager() {
        return configManager;
    }
}
