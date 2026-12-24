package io.github.vrooyenjs.filedimension.rule;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.vrooyenjs.filedimension.read.FileSize;
import org.junit.jupiter.api.Test;

/** Covers how the size of a file is judged. */
class DimensionsTest {

    /** The default limits. */
    private static final Dimensions LIMITS = Dimensions.of(120, 400, 10);

    @Test
    void aFileAtTheSoftLimitsHasNoFindings() {
        assertThat(LIMITS.check(new FileSize(120, 7, 400))).isEmpty();
    }

    @Test
    void aWideFileNamesItsWidestLine() {
        assertThat(LIMITS.check(new FileSize(133, 7, 400)))
                .containsExactly(
                        new Finding(
                                7,
                                Severity.FAIL,
                                "is 133 characters wide; the hard limit is 132."));
    }

    @Test
    void eachDimensionIsJudgedOnItsOwn() {
        assertThat(LIMITS.check(new FileSize(121, 7, 441)))
                .containsExactly(
                        new Finding(
                                7, Severity.WARN, "is 121 characters wide; the soft limit is 120."),
                        new Finding(0, Severity.FAIL, "has 441 lines; the hard limit is 440."));
    }
}
