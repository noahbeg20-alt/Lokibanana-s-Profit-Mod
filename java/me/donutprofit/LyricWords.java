package me.donutprofit;

/** When each word starts and where it lands. No Minecraft code in here. */
final class LyricWords {
    static final String[] MODES = {"Whole Line", "Word By Word", "Karaoke", "Fly Together",
            "One Word", "Scatter", "Stack", "Staircase"};
    static final int LINE = 0, BUILD = 1, KARAOKE = 2, FLY = 3, ONE = 4, SCATTER = 5, STACK = 6, STAIRS = 7;

    static final String[] AREAS = {"My Spot", "Middle", "Top", "Bottom", "Left", "Right", "Around Aim", "Anywhere"};
    static final int MY_SPOT = 0, ANYWHERE = 7;

    /**
     * The lyrics only say when a line starts, so the words are spread over it by their length.
     * next is when the following line starts.
     */
    static long[] times(String[] words, long start, long next) {
        long[] out = new long[words.length];
        int total = 0;
        for (String w : words) total += w.length() + 2;
        double span = Math.max(0, Math.min((next - start) * 0.85, words.length * 450.0));
        int before = 0;
        for (int i = 0; i < words.length; i++) {
            out[i] = start + (long) (span * before / total);
            before += words[i].length() + 2;
        }
        return out;
    }

    /** A steady "random" number from 0 to 1. */
    static float roll(long seed, int which) {
        long v = (seed * 31 + which) * 0x9E3779B97F4A7C15L;
        v ^= v >>> 29;
        v *= 0xBF58476D1CE4E5B9L;
        return (v >>> 40) / (float) (1 << 24);
    }

    /**
     * Where the middle of a word or line goes, as fractions of the screen. count is which word this is:
     * words that follow each other are kept in different places.
     */
    static float[] spot(int area, int count, long seed) {
        float x = switch (area) {
            case 4 -> 0.2F;
            case 5 -> 0.8F;
            default -> 0.5F;
        };
        float y = switch (area) {
            case 2 -> 0.16F;
            case 3 -> 0.72F;
            default -> 0.42F;
        };
        if (area == 6) { // a ring that leaves the crosshair clear
            double a = count * 2.4;
            x = 0.5F + (float) Math.cos(a) * 0.24F;
            y = 0.48F + (float) Math.sin(a) * 0.24F;
        } else if (area == ANYWHERE) { // a 4 by 3 grid, visited five cells at a time
            int cell = Math.floorMod(count * 5, 12);
            x = 0.17F + (cell % 4) * 0.22F + (roll(seed, 1) - 0.5F) * 0.08F;
            y = 0.18F + (cell / 4) * 0.23F + (roll(seed, 2) - 0.5F) * 0.07F;
        }
        return new float[]{x, y};
    }
}
