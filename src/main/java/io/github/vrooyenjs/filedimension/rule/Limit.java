package io.github.vrooyenjs.filedimension.rule;

import java.util.Optional;

/**
 * A soft and a hard limit on a count: over the soft one warns, over the hard one fails.
 *
 * @param soft the most before a warning
 * @param hard the most before a failure
 */
public record Limit(int soft, int hard) {

    /** No limit at all. */
    private static final Limit NONE = new Limit(Integer.MAX_VALUE, Integer.MAX_VALUE);

    /** One whole, in percent. */
    private static final int WHOLE = 100;

    /**
     * A soft limit, with a hard limit some percent above it. A fraction is rounded down.
     *
     * @param soft the most before a warning; 0 for no limit
     * @param variance how many percent the hard limit is above the soft one
     * @return the limit
     * @throws IllegalArgumentException if a value is negative
     */
    public static Limit of(int soft, int variance) {
        if (soft < 0) {
            throw new IllegalArgumentException("A limit must be 0 or more, but is " + soft + ".");
        }
        if (variance < 0) {
            throw new IllegalArgumentException(
                    "The variance must be 0 or more, but is " + variance + ".");
        }
        if (soft == 0) {
            return NONE;
        }
        long hard = soft + (long) soft * variance / WHOLE;
        return new Limit(soft, (int) Math.min(hard, Integer.MAX_VALUE));
    }

    /**
     * Judges a count against the limits.
     *
     * @param count the count
     * @return a failure over the hard limit, a warning over the soft one, or empty
     */
    public Optional<Severity> judge(int count) {
        if (count > hard) {
            return Optional.of(Severity.FAIL);
        }
        return count > soft ? Optional.of(Severity.WARN) : Optional.empty();
    }

    /**
     * Names the limit that a severity breaks.
     *
     * @param severity the severity
     * @return for example {@code the hard limit is 440}
     */
    public String describe(Severity severity) {
        return severity == Severity.FAIL
                ? "the hard limit is " + hard
                : "the soft limit is " + soft;
    }
}
