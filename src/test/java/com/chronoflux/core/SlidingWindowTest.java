package com.chronoflux.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlidingWindowTest {
    @Test
    void totalsTrackWindowAndEvictOldTicks() {
        SlidingWindow window = new SlidingWindow(5, 3);
        window.record(0, new double[]{1, 2, 3});
        assertEquals(1, window.total(0));
        assertEquals(2, window.total(1));
        assertEquals(3, window.total(2));

        window.record(5, new double[]{0, 0, 1});
        assertEquals(0, window.total(0), "tick 0 left the 5-tick window");
        assertEquals(0, window.total(1));
        assertEquals(1, window.total(2));
    }

    @Test
    void skippedTicksAreFilledWithZeroes() {
        SlidingWindow window = new SlidingWindow(4, 1);
        window.record(0, new double[]{5});
        window.record(3, new double[]{2});
        assertEquals(7, window.total(0));
        window.record(4, new double[]{0});
        assertEquals(2, window.total(0), "records from ticks 0 and 1 are evicted");
    }

    @Test
    void staleRecordingIsIgnored() {
        SlidingWindow window = new SlidingWindow(10, 1);
        window.record(10, new double[]{1});
        window.record(5, new double[]{100});
        assertEquals(1, window.total(0));
    }

    @Test
    void largeGapResetsWindow() {
        SlidingWindow window = new SlidingWindow(10, 1);
        window.record(0, new double[]{9});
        window.record(1000, new double[]{1});
        assertEquals(1, window.total(0));
        assertTrue(!window.isEmpty());
    }

    @Test
    void ratePerSecondUsesWindowLength() {
        SlidingWindow window = new SlidingWindow(20, 1);
        window.record(0, new double[]{10});
        assertEquals(10.0, window.ratePerSecond(0, 20.0), 1e-9);
        window.record(1, new double[]{0});
        assertEquals(10.0, window.ratePerSecond(0, 20.0), 1e-9);
    }
}
