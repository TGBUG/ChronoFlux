package com.chronoflux.core;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpeedEngineTest {
    private static final double[] MIN = {0.25, 0.25, 0.10};
    private static final double[] MAX = {4.0, 4.0, 8.0};

    private static Map<ActionType, ActionCoefficients> table(ActionType action, double mob, double block, double world) {
        Map<ActionType, ActionCoefficients> map = new EnumMap<>(ActionType.class);
        for (ActionType type : ActionType.ALL) {
            map.put(type, new ActionCoefficients(0, 0, 0));
        }
        map.put(action, new ActionCoefficients(mob, block, world));
        return map;
    }

    @Test
    void positiveCoefficientAccelerates() {
        SpeedEngine engine = new SpeedEngine();
        double[] rates = new double[ActionType.ALL.length];
        rates[ActionType.MINE.ordinal()] = 2.0;
        engine.evaluate(rates, table(ActionType.MINE, 0.0, 0.1, 0.0), EnumSet.noneOf(ActionType.class), MIN, MAX, 1.0, true);
        assertEquals(Math.exp(0.2), engine.target(Domain.BLOCK), 1e-9);
        assertEquals(1.0, engine.target(Domain.MOB), 1e-9);
    }

    @Test
    void negativeCoefficientSlowsDown() {
        SpeedEngine engine = new SpeedEngine();
        double[] rates = new double[ActionType.ALL.length];
        rates[ActionType.CHAT.ordinal()] = 1.0;
        engine.evaluate(rates, table(ActionType.CHAT, 0.0, 0.0, -0.5), EnumSet.noneOf(ActionType.class), MIN, MAX, 1.0, true);
        assertEquals(Math.exp(-0.5), engine.target(Domain.WORLD), 1e-9);
    }

    @Test
    void clampsToConfiguredBounds() {
        SpeedEngine engine = new SpeedEngine();
        double[] rates = new double[ActionType.ALL.length];
        rates[ActionType.CHAT.ordinal()] = 100.0;
        engine.evaluate(rates, table(ActionType.CHAT, 0.0, 0.0, -5.0), EnumSet.noneOf(ActionType.class), MIN, MAX, 1.0, true);
        assertEquals(0.10, engine.target(Domain.WORLD), 1e-9);
    }

    @Test
    void sensitivityScalesContribution() {
        SpeedEngine engine = new SpeedEngine();
        double[] rates = new double[ActionType.ALL.length];
        rates[ActionType.ATTACK.ordinal()] = 1.0;
        engine.evaluate(rates, table(ActionType.ATTACK, 0.2, 0.0, 0.0), EnumSet.noneOf(ActionType.class), MIN, MAX, 2.0, true);
        assertEquals(Math.exp(0.4), engine.target(Domain.MOB), 1e-9);
    }

    @Test
    void disabledActionsDoNotContribute() {
        SpeedEngine engine = new SpeedEngine();
        double[] rates = new double[ActionType.ALL.length];
        rates[ActionType.MINE.ordinal()] = 10.0;
        engine.evaluate(rates, table(ActionType.MINE, 0.0, 0.1, 0.0),
            EnumSet.of(ActionType.MINE), MIN, MAX, 1.0, true);
        assertEquals(1.0, engine.target(Domain.BLOCK), 1e-9);
    }

    @Test
    void disabledModResetsTargets() {
        SpeedEngine engine = new SpeedEngine();
        double[] rates = new double[ActionType.ALL.length];
        rates[ActionType.MINE.ordinal()] = 10.0;
        engine.evaluate(rates, table(ActionType.MINE, 0.0, 0.1, 0.0),
            EnumSet.noneOf(ActionType.class), MIN, MAX, 1.0, false);
        assertEquals(1.0, engine.target(Domain.BLOCK), 1e-9);
    }

    @Test
    void smoothingFollowsHalfLife() {
        SpeedEngine engine = new SpeedEngine();
        double[] rates = new double[ActionType.ALL.length];
        rates[ActionType.MOVE.ordinal()] = 10.0;
        engine.evaluate(rates, table(ActionType.MOVE, 0.5, 0.0, 0.0),
            EnumSet.noneOf(ActionType.class), MIN, MAX, 1.0, true);
        double target = engine.target(Domain.MOB);
        engine.smooth(1.0);
        assertEquals((1.0 + target) / 2.0, engine.current(Domain.MOB), 1e-9);
        engine.smooth(1.0);
        assertEquals(1.0 + 0.75 * (target - 1.0), engine.current(Domain.MOB), 1e-9);
    }

    @Test
    void instantaneousSmoothingSnaps() {
        SpeedEngine engine = new SpeedEngine();
        double[] rates = new double[ActionType.ALL.length];
        rates[ActionType.MOVE.ordinal()] = 10.0;
        engine.evaluate(rates, table(ActionType.MOVE, 0.5, 0.0, 0.0),
            EnumSet.noneOf(ActionType.class), MIN, MAX, 1.0, true);
        engine.smooth(0.0);
        assertEquals(engine.target(Domain.MOB), engine.current(Domain.MOB), 1e-9);
    }
}
