package com.chronoflux.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChunkAreaTest {
    @Test
    void radiusTwoIsThirteenChunks() {
        List<Long> chunks = ChunkArea.circle(0, 0, 2);
        assertEquals(13, chunks.size());
        assertEquals(13, new HashSet<>(chunks).size());
        assertTrue(chunks.contains(ChunkArea.pack(0, 2)));
        assertFalse(chunks.contains(ChunkArea.pack(2, 2)));
    }

    @Test
    void radiusZeroIsCenterOnly() {
        assertEquals(List.of(ChunkArea.pack(4, -7)), ChunkArea.circle(4, -7, 0));
    }

    @Test
    void packingRoundTripsNegativeCoordinates() {
        long packed = ChunkArea.pack(-12345, 67890);
        assertEquals(-12345, ChunkArea.unpackX(packed));
        assertEquals(67890, ChunkArea.unpackZ(packed));
    }

    @Test
    void boundaryUsesInclusiveCircle() {
        assertTrue(ChunkArea.contains(0, 3, 3));
        assertTrue(ChunkArea.contains(3, 0, 3));
        assertFalse(ChunkArea.contains(3, 1, 3));
    }
}
