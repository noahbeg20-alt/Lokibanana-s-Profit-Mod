package me.donutprofit;

/** Bright colours for crowds, lights and fireworks. */
final class ArenaShade {
    private static final int[] BRIGHT = {0xFF8B5CF6, 0xFFEF4444, 0xFFF59E0B, 0xFF10B981, 0xFF3B82F6, 0xFFEC4899};

    static int crowd(int i) {
        return BRIGHT[Math.floorMod(i, BRIGHT.length)];
    }
}
