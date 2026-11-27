package com.chronoflux.core;

/** Mutable coefficient triplet: how strongly one action pushes each domain. */
public final class ActionCoefficients {
    public double mob;
    public double block;
    public double world;

    public ActionCoefficients() {
    }

    public ActionCoefficients(double mob, double block, double world) {
        this.mob = mob;
        this.block = block;
        this.world = world;
    }

    public double get(Domain domain) {
        return switch (domain) {
            case MOB -> mob;
            case BLOCK -> block;
            case WORLD -> world;
        };
    }

    public void set(Domain domain, double value) {
        switch (domain) {
            case MOB -> mob = value;
            case BLOCK -> block = value;
            case WORLD -> world = value;
        }
    }

    public ActionCoefficients copy() {
        return new ActionCoefficients(mob, block, world);
    }
}
