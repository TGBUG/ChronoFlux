package com.chronoflux.core;

/**
 * A per-player ring buffer of per-tick action counts.
 *
 * <p>Every tick contains one {@code double[actionCount]} slot. Recording a tick evicts the
 * counts of the tick that just left the window, so {@link #total(int)} always reflects
 * activity over the configured sampling window.
 */
public final class SlidingWindow {
    private final int windowTicks;
    private final int actionCount;
    private final double[] slots;
    private final double[] totals;
    private int cursor;
    private long lastTick = Long.MIN_VALUE;
    private boolean empty = true;

    public SlidingWindow(int windowTicks, int actionCount) {
        if (windowTicks <= 0) {
            throw new IllegalArgumentException("windowTicks must be > 0");
        }
        this.windowTicks = windowTicks;
        this.actionCount = actionCount;
        this.slots = new double[windowTicks * actionCount];
        this.totals = new double[actionCount];
    }

    public int windowTicks() {
        return windowTicks;
    }

    public int actionCount() {
        return actionCount;
    }

    public long lastTick() {
        return lastTick;
    }

    /** Records counts for the given server tick, filling skipped ticks with zeroes. */
    public void record(long tick, double[] counts) {
        if (counts.length != actionCount) {
            throw new IllegalArgumentException("counts length " + counts.length + " != " + actionCount);
        }
        if (!empty && tick <= lastTick) {
            return;
        }
        if (!empty && tick - lastTick > windowTicks * 2L) {
            clear();
        }
        if (empty) {
            cursor = (int) Math.floorMod(tick, (long) windowTicks);
            empty = false;
        } else {
            for (long t = lastTick + 1; t <= tick; t++) {
                int slot = (int) Math.floorMod(t, (long) windowTicks);
                int base = slot * actionCount;
                for (int a = 0; a < actionCount; a++) {
                    totals[a] -= slots[base + a];
                    slots[base + a] = 0.0;
                }
                cursor = slot;
            }
        }
        lastTick = tick;
        int base = cursor * actionCount;
        for (int a = 0; a < actionCount; a++) {
            double value = counts[a];
            slots[base + a] = value;
            totals[a] += value;
        }
    }

    public double total(int action) {
        return totals[action];
    }

    public double ratePerSecond(int action, double ticksPerSecond) {
        return totals[action] * ticksPerSecond / windowTicks;
    }

    public void clear() {
        java.util.Arrays.fill(slots, 0.0);
        java.util.Arrays.fill(totals, 0.0);
        cursor = 0;
        lastTick = Long.MIN_VALUE;
        empty = true;
    }

    public boolean isEmpty() {
        return empty;
    }
}
