package com.chronoflux.core;

/**
 * The three independently-scaled temporal domains.
 *
 * <p>MOB    - server-side entity ticking (movement, AI, projectiles, item entities, ...).
 * <p>BLOCK  - block ticking (random ticks such as crop growth / leaf decay, scheduled ticks
 *             such as redstone and fluid flow, block entity ticks such as furnaces).
 * <p>WORLD  - the world clock (day/night cycle). It does not change the server tick rate, so
 *             networking and player movement remain stable at 20 TPS.
 */
public enum Domain {
    MOB("mob"),
    BLOCK("block"),
    WORLD("world");

    private final String id;

    Domain(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Domain byId(String id) {
        for (Domain domain : values()) {
            if (domain.id.equalsIgnoreCase(id)) {
                return domain;
            }
        }
        return null;
    }

    public static final Domain[] ALL = values();
}
