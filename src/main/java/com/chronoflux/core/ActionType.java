package com.chronoflux.core;

/**
 * Every player behaviour that ChronoFlux can observe.
 *
 * <p>Default coefficients are expressed in log-space: a coefficient c means that one unit of
 * this action per second pushes the target multiplier of a domain by c in natural-log space
 * (multiplier = exp(sum(rate * coefficient))). Positive values accelerate, negative values
 * slow down. The defaults are deliberately moderate and can all be edited in the config.
 */
public enum ActionType {
    MOVE("move", "blocks/s", 0.010, 0.000, 0.006),
    SPRINT("sprint", "blocks/s", 0.014, 0.000, 0.008),
    JUMP("jump", "jumps/s", 0.025, 0.000, 0.012),
    MINE("mine", "blocks/s", 0.020, 0.120, 0.020),
    PLACE("place", "blocks/s", 0.010, 0.070, 0.010),
    ATTACK("attack", "hits/s", 0.080, 0.000, 0.015),
    KILL("kill", "kills/s", 0.400, 0.000, 0.040),
    HURT("hurt", "hits-taken/s", 0.150, 0.000, 0.030),
    USE_ITEM("use_item", "uses/s", 0.020, 0.020, 0.010),
    INTERACT("interact", "interactions/s", 0.010, 0.045, 0.006),
    CONTAINER("container", "clicks/s", 0.000, 0.000, -0.030),
    HOTBAR("hotbar", "switches/s", 0.000, 0.000, 0.000),
    CHAT("chat", "messages/s", -0.020, 0.000, -0.800),
    SNEAK("sneak", "seconds/s", -0.020, 0.000, -0.120),
    SLEEP("sleep", "events/s", -0.100, 0.000, -0.200),
    DEATH("death", "deaths/s", -0.150, 0.000, -2.000),
    XP("xp", "points/s", 0.002, 0.000, 0.001),
    IDLE("idle", "seconds/s", 0.010, 0.000, 0.100),
    EAT("eat", "items/s", 0.015, 0.000, 0.004),
    CRAFT("craft", "items/s", 0.005, 0.020, 0.004);

    private final String id;
    private final String unit;
    private final double defaultMob;
    private final double defaultBlock;
    private final double defaultWorld;

    ActionType(String id, String unit, double defaultMob, double defaultBlock, double defaultWorld) {
        this.id = id;
        this.unit = unit;
        this.defaultMob = defaultMob;
        this.defaultBlock = defaultBlock;
        this.defaultWorld = defaultWorld;
    }

    public String id() {
        return id;
    }

    public String unit() {
        return unit;
    }

    public double defaultCoefficient(Domain domain) {
        return switch (domain) {
            case MOB -> defaultMob;
            case BLOCK -> defaultBlock;
            case WORLD -> defaultWorld;
        };
    }

    public static ActionType byId(String id) {
        for (ActionType type : values()) {
            if (type.id.equalsIgnoreCase(id)) {
                return type;
            }
        }
        return null;
    }

    public static final ActionType[] ALL = values();
}
