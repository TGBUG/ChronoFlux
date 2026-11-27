package com.chronoflux.core;

import java.util.Collection;

/** Folds per-player sliding windows into one activity-rate vector. */
public final class RateAggregator {
    private RateAggregator() {
    }

    /**
     * @param windows      one window per online player
     * @param actionCount  number of actions
     * @param mode         aggregation strategy
     * @param ticksPerSecond the server's fixed tick rate (20)
     * @return rates in actions per second, indexed by {@link ActionType#ordinal()}
     */
    public static double[] aggregate(Collection<SlidingWindow> windows, int actionCount,
                                     AggregationMode mode, double ticksPerSecond) {
        double[] result = new double[actionCount];
        if (windows.isEmpty()) {
            return result;
        }
        for (SlidingWindow window : windows) {
            for (int a = 0; a < actionCount; a++) {
                double rate = window.ratePerSecond(a, ticksPerSecond);
                switch (mode) {
                    case SUM -> result[a] += rate;
                    case MAX -> result[a] = Math.max(result[a], rate);
                    case AVERAGE -> result[a] += rate / windows.size();
                }
            }
        }
        return result;
    }
}
