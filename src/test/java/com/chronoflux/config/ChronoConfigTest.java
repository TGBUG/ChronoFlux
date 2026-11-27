package com.chronoflux.config;

import com.chronoflux.core.ActionType;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChronoConfigTest {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    @Test
    void defaultsContainEveryAction() {
        ChronoConfig config = new ChronoConfig();
        config.normalize();
        for (ActionType type : ActionType.ALL) {
            assertNotNull(config.actions.get(type.id()), "missing action " + type.id());
        }
        assertEquals(ActionType.ALL.length, config.actions.size());
    }

    @Test
    void partialFileGetsMissingActionsAndKeepsExistingValues() {
        ChronoConfig config = new ChronoConfig();
        config.actions = new LinkedHashMap<>();
        ChronoConfig.ActionConfig mining = new ChronoConfig.ActionConfig();
        mining.coefficients.mob = 0.0;
        mining.coefficients.block = 0.5;
        mining.coefficients.world = 0.1;
        config.actions.put("mine", mining);
        config.normalize();
        assertEquals(0.5, config.actions.get("mine").coefficients.block);
        assertEquals(0.5, config.resolvedCoefficients().get(ActionType.MINE).block);
        assertNotNull(config.actions.get("move"));
    }

    @Test
    void normalizationClampsAbsurdValues() {
        ChronoConfig config = new ChronoConfig();
        config.sampling.windowTicks = 0;
        config.sampling.evaluateEveryTicks = 99999;
        config.smoothing.halfLifeTicks = -5;
        config.sensitivity = 1000;
        config.limits.mob.min = 9.0;
        config.limits.mob.max = 0.1;
        config.actions.get("chat").coefficients.world = -9999;
        config.normalize();
        assertEquals(20, config.sampling.windowTicks);
        assertEquals(20, config.sampling.evaluateEveryTicks);
        assertEquals(0.0, config.smoothing.halfLifeTicks);
        assertEquals(100.0, config.sensitivity);
        assertTrue(config.limits.mob.min <= config.limits.mob.max);
        assertEquals(-50.0, config.actions.get("chat").coefficients.world);
    }

    @Test
    void jsonRoundTripPreservesDefaults() {
        ChronoConfig config = new ChronoConfig();
        config.normalize();
        String json = GSON.toJson(config);
        ChronoConfig loaded = GSON.fromJson(json, ChronoConfig.class);
        assertNotNull(loaded);
        loaded.normalize();
        assertEquals(config.sensitivity, loaded.sensitivity);
        assertEquals(config.actions.size(), loaded.actions.size());
        for (ActionType type : ActionType.ALL) {
            assertEquals(
                config.actions.get(type.id()).coefficients.world,
                loaded.actions.get(type.id()).coefficients.world,
                1e-9);
        }
    }

    @Test
    void disabledActionIsExcludedAtRuntime() {
        ChronoConfig config = new ChronoConfig();
        config.actions.get("chat").enabled = false;
        config.normalize();
        assertTrue(config.resolvedDisabledActions().contains(ActionType.CHAT));
        assertFalse(config.resolvedDisabledActions().contains(ActionType.MINE));
    }
}
