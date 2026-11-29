package com.chronoflux.core;

import java.util.ArrayList;
import java.util.List;

/** Pure-Java chunk circle math, easy to unit test. */
public final class ChunkArea {
    private ChunkArea() {
    }

    /** Inclusive circular radius measured in chunks: radius 0 = the center chunk only. */
    public static boolean contains(int deltaX, int deltaZ, int radius) {
        return deltaX * deltaX + deltaZ * deltaZ <= radius * radius;
    }

    /** Returns packed chunk coordinates (see {@link #pack}) in a deterministic row-major order. */
    public static List<Long> circle(int centerX, int centerZ, int radius) {
        List<Long> chunks = new ArrayList<>();
        int r = Math.max(0, radius);
        for (int dz = -r; dz <= r; dz++) {
            for (int dx = -r; dx <= r; dx++) {
                if (contains(dx, dz, r)) {
                    chunks.add(pack(centerX + dx, centerZ + dz));
                }
            }
        }
        return chunks;
    }

    public static long pack(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) ^ (chunkZ & 0xFFFFFFFFL);
    }

    public static int unpackX(long packed) {
        return (int) (packed >> 32);
    }

    public static int unpackZ(long packed) {
        return (int) packed;
    }
}
