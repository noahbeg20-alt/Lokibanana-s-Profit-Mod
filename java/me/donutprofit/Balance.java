package me.donutprofit;

/**
 * Catches money changes that no chat message explained, by watching the sidebar balance.
 * No Minecraft code in here.
 */
final class Balance {
    private Double last;
    private double explained;

    /** A chat message already counted this much. */
    void counted(double amount) {
        explained += amount;
    }

    /** Call when you leave the server, so time away isn't counted. */
    void forget() {
        last = null;
        explained = 0;
    }

    /** Give it each settled sidebar balance. Returns the change still to be counted, usually 0. */
    double seen(double money) {
        if (money <= 0) return 0; // a sidebar that is still loading
        if (last == null) {
            last = money;
            explained = 0;
            return 0;
        }
        if (money == last) return 0;
        double gap = money - last - explained;
        // the sidebar is rounded (1.2B), so ignore leftovers that are only rounding
        double unit = money >= 1e12 ? 1e12 : money >= 1e9 ? 1e9 : money >= 1e6 ? 1e6 : money >= 1e3 ? 1e3 : 1;
        if (explained != 0 && Math.abs(gap) <= unit * 0.1) gap = 0;
        last = money;
        explained = 0;
        return gap;
    }
}
