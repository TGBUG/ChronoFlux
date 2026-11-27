package com.chronoflux.core;

import java.util.Map;
import java.util.Set;

/**
 * Turns measured action rates into target multipliers and smoothly approaches them.
 *
 * <p>Math: each action contributes {@code rate * coefficient * sensitivity} in natural-log
 * space. Contributions are summed per domain and exponentiated, then clamped. Working in
 * log space keeps acceleration and deceleration symmetric and prevents any single action
 * from producing an absurd value.
 */
public final class SpeedEngine {
    public static final double TICKS_PER_SECOND = 20.0;

    private final double[] current = {1.0, 1.0, 1.0};
    private final double[] target = {1.0, 1.0, 1.0};
    private final double[] lastLog = new double[Domain.ALL.length];
    private final double[][] lastActionLog = new double[ActionType.ALL.length][Domain.ALL.length];

    public double current(Domain domain) {
        return current[domain.ordinal()];
    }

    public double target(Domain domain) {
        return target[domain.ordinal()];
    }

    public double lastLogContribution(Domain domain) {
        return lastLog[domain.ordinal()];
    }

    public double lastActionContribution(ActionType action, Domain domain) {
        return lastActionLog[action.ordinal()][domain.ordinal()];
    }

    public void evaluate(double[] ratesPerSecond,
                         Map<ActionType, ActionCoefficients> coefficients,
                         Set<ActionType> disabledActions,
                         double[] minMultiplier,
                         double[] maxMultiplier,
                         double sensitivity,
                         boolean enabled) {
        for (double[] row : lastActionLog) {
            java.util.Arrays.fill(row, 0.0);
        }
        for (int d = 0; d < Domain.ALL.length; d++) {
            lastLog[d] = 0.0;
        }
        if (enabled) {
            for (ActionType action : ActionType.ALL) {
                if (disabledActions.contains(action)) {
                    continue;
                }
                double rate = ratesPerSecond[action.ordinal()];
                if (rate <= 0.0) {
                    continue;
                }
                ActionCoefficients coeff = coefficients.get(action);
                if (coeff == null) {
                    continue;
                }
                for (Domain domain : Domain.ALL) {
                    double contribution = rate * coeff.get(domain) * sensitivity;
                    if (contribution == 0.0) {
                        continue;
                    }
                    lastActionLog[action.ordinal()][domain.ordinal()] = contribution;
                    lastLog[domain.ordinal()] += contribution;
                }
            }
        }
        for (Domain domain : Domain.ALL) {
            int d = domain.ordinal();
            double value = enabled ? Math.exp(lastLog[d]) : 1.0;
            target[d] = clamp(value, minMultiplier[d], maxMultiplier[d]);
        }
    }

    /** Exponential approach towards the target, expressed as a half-life in ticks. */
    public void smooth(double halfLifeTicks) {
        if (halfLifeTicks <= 0.0) {
            System.arraycopy(target, 0, current, 0, current.length);
            return;
        }
        double alpha = 1.0 - Math.pow(0.5, 1.0 / halfLifeTicks);
        for (int d = 0; d < current.length; d++) {
            current[d] += (target[d] - current[d]) * alpha;
            if (Math.abs(target[d] - current[d]) < 1.0e-5) {
                current[d] = target[d];
            }
        }
    }

    public void reset() {
        java.util.Arrays.fill(current, 1.0);
        java.util.Arrays.fill(target, 1.0);
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
