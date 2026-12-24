package io.github.vrooyenjs.filedimension.rule;

import io.github.vrooyenjs.filedimension.read.FileSize;
import java.util.ArrayList;
import java.util.List;

/**
 * The limits on the dimensions of a file.
 *
 * @param x the limit on its width, in characters
 * @param y the limit on its count of lines
 */
public record Dimensions(Limit x, Limit y) {

    /**
     * Soft limits, with hard limits some percent above them.
     *
     * @param x the most characters in a line before a warning; 0 for no limit
     * @param y the most lines before a warning; 0 for no limit
     * @param variance how many percent each hard limit is above its soft one
     * @return the limits
     * @throws IllegalArgumentException if a value is negative
     */
    public static Dimensions of(int x, int y, int variance) {
        return new Dimensions(Limit.of(x, variance), Limit.of(y, variance));
    }

    /**
     * Judges the size of a file.
     *
     * @param size the size
     * @return each break, the width first; none if the file keeps to its limits
     */
    public List<Finding> check(FileSize size) {
        List<Finding> findings = new ArrayList<>();
        x.judge(size.width())
                .ifPresent(severity -> {
                    String why =
                            "is "
                                    + size.width()
                                    + " characters wide; "
                                    + x.describe(severity)
                                    + ".";
                    findings.add(new Finding(size.widestLine(), severity, why));
                });
        y.judge(size.lines())
                .ifPresent(severity -> {
                    String why = "has " + size.lines() + " lines; " + y.describe(severity) + ".";
                    findings.add(new Finding(0, severity, why));
                });
        return findings;
    }
}
