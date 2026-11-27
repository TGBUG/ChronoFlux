package com.chronoflux.core;

/** How per-player activity is folded into one server-wide activity figure. */
public enum AggregationMode {
    /** Mean activity per online player. One busy player in a crowd of idle players is diluted. */
    AVERAGE,
    /** Sum of all players' activity. More players = faster world. */
    SUM,
    /** The busiest player drives the world. */
    MAX;

    public static AggregationMode byId(String id) {
        if (id == null) {
            return AVERAGE;
        }
        for (AggregationMode mode : values()) {
            if (mode.name().equalsIgnoreCase(id)) {
                return mode;
            }
        }
        return AVERAGE;
    }
}
