package com.chronoflux.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RateAggregatorTest {
    private static SlidingWindow window(int windowTicks, int actions, long tick, double... firstTickCounts) {
        SlidingWindow window = new SlidingWindow(windowTicks, actions);
        window.record(tick, firstTickCounts);
        return window;
    }

    @Test
    void averageAggregation() {
        List<SlidingWindow> windows = List.of(
            window(20, 1, 0, 20.0),
            window(20, 1, 0, 0.0)
        );
        double[] rates = RateAggregator.aggregate(windows, 1, AggregationMode.AVERAGE, 20.0);
        assertEquals(10.0, rates[0], 1e-9);
    }

    @Test
    void sumAggregation() {
        List<SlidingWindow> windows = List.of(
            window(20, 1, 0, 20.0),
            window(20, 1, 0, 0.0)
        );
        double[] rates = RateAggregator.aggregate(windows, 1, AggregationMode.SUM, 20.0);
        assertEquals(20.0, rates[0], 1e-9);
    }

    @Test
    void maxAggregation() {
        List<SlidingWindow> windows = List.of(
            window(20, 1, 0, 20.0),
            window(20, 1, 0, 5.0)
        );
        double[] rates = RateAggregator.aggregate(windows, 1, AggregationMode.MAX, 20.0);
        assertEquals(20.0, rates[0], 1e-9);
    }

    @Test
    void emptyServerProducesZeroRates() {
        double[] rates = RateAggregator.aggregate(List.of(), 3, AggregationMode.AVERAGE, 20.0);
        assertEquals(0.0, rates[0]);
        assertEquals(0.0, rates[1]);
        assertEquals(0.0, rates[2]);
    }
}
