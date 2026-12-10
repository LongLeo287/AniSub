package com.anisub.runtime.ai;

/**
 * Speech-rate choice. The user rate (0.8-1.3, default 1.0) is the base. When the cue end is
 * known the runtime may adjust automatically so a phrase fits its remaining window. The normal
 * adjustment is conservative (0.95-1.15 of the base), but dense, bounded subtitle slots may
 * require more acceleration to avoid making the next cue late; the absolute cap remains 1.8x.
 * Unknown end means natural (base) rate.
 */
public final class RatePolicy {
    public static final float USER_MIN = 0.8f, USER_MAX = 1.3f, USER_DEFAULT = 1.0f;
    public static final float AUTO_MIN = 0.95f, AUTO_MAX = 1.15f, AUTO_ABSOLUTE_MAX = 1.8f;
    /** Conservative initial estimate, refined by measured synthesis (Vietnamese, vais1000). */
    public static final double DEFAULT_UNITS_PER_SECOND = 11.0;
    private double unitsPerSecond = DEFAULT_UNITS_PER_SECOND;

    public static boolean validUserRate(double rate) {
        // Compare against the decimal bounds (0.8/1.3), not their float widening.
        return !Double.isNaN(rate) && !Double.isInfinite(rate) && rate >= 0.8 - 1e-9 && rate <= 1.3 + 1e-9;
    }

    /**
     * @param units text length in UTF-16 units
     * @param windowMs remaining wall-clock window for the phrase, or a negative value when unknown
     * @param userRate validated user base rate
     */
    public synchronized float choose(int units, long windowMs, float userRate) {
        float base = Math.max(USER_MIN, Math.min(USER_MAX, userRate));
        if (windowMs <= 0 || units <= 0) return base;
        double naturalMs = units / unitsPerSecond * 1000.0 / base;
        double auto = naturalMs / windowMs;
        // A phrase that already fits keeps its natural speed (slowing down never helps sync).
        if (auto < 1.0) auto = 1.0;
        if (auto > AUTO_MAX) auto = AUTO_MAX;
        // The relative cap protects normal speech. A known short subtitle slot is a stronger
        // synchronization constraint, so allow the requested speed to reach a bounded absolute
        // ceiling instead of serially pushing every following cue late.
        double requested = base * auto;
        double fit = naturalMs / windowMs * base;
        return (float) Math.min(AUTO_ABSOLUTE_MAX, Math.max(requested, fit));
    }

    /** Learn the speaking rate from a real synthesis at a known speed (bounded EMA). */
    public synchronized void observe(int units, double audioSeconds, float speed) {
        if (units < 8 || audioSeconds <= 0.2 || speed <= 0) return;
        double natural = units / (audioSeconds * speed);
        if (natural < 3 || natural > 40) return;
        unitsPerSecond = unitsPerSecond * 0.8 + natural * 0.2;
    }

    public synchronized double unitsPerSecond() { return unitsPerSecond; }
}
