package de.seedmap;

import java.util.Random;

/** Minecraft's structure placement math (no Minecraft classes, so testable on its own). */
final class Placement {
    /** Candidate chunk {x, z} for region (rx, rz). */
    static int[] candidate(long seed, int rx, int rz, int spacing, int separation, int salt, boolean triangular) {
        Random r = new Random(rx * 341873128712L + rz * 132897987541L + seed + salt);
        int n = spacing - separation;
        int ox = triangular ? (r.nextInt(n) + r.nextInt(n)) / 2 : r.nextInt(n);
        int oz = triangular ? (r.nextInt(n) + r.nextInt(n)) / 2 : r.nextInt(n);
        return new int[] { rx * spacing + ox, rz * spacing + oz };
    }

    static Random largeFeature(long seed, int cx, int cz) {
        Random r = new Random(seed);
        long a = r.nextLong(), b = r.nextLong();
        r.setSeed((cx * a) ^ (cz * b) ^ seed);
        return r;
    }

    /** Outposts: only every fifth candidate. */
    static boolean outpostRoll(long seed, int cx, int cz) {
        Random r = new Random((long) ((cx >> 4) ^ (cz >> 4) << 4) ^ seed);
        r.nextInt();
        return r.nextInt(5) == 0;
    }
}
