package io.github.vrooyenjs.filedimension.rule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Covers how the hard limit follows from the soft one, and how a count is judged. */
class LimitTest {

    @ParameterizedTest
    @CsvSource({
        "400, 10, 440",
        "120, 10, 132",
        "125, 10, 137",
        "9, 10, 9",
        "400, 0, 400",
        "400, 150, 1000",
        "2147483647, 10, 2147483647"
    })
    void theHardLimitIsTheVarianceAboveTheSoftOne(int soft, int variance, int hard) {
        assertThat(Limit.of(soft, variance)).isEqualTo(new Limit(soft, hard));
    }

    @Test
    void aCountAtALimitKeepsToIt() {
        Limit limit = Limit.of(400, 10);

        assertThat(limit.judge(400)).isEmpty();
        assertThat(limit.judge(401)).contains(Severity.WARN);
        assertThat(limit.judge(440)).contains(Severity.WARN);
        assertThat(limit.judge(441)).contains(Severity.FAIL);
    }

    @Test
    void zeroMeansNoLimit() {
        assertThat(Limit.of(0, 10).judge(Integer.MAX_VALUE)).isEmpty();
    }

    @Test
    void aNegativeValueIsWrong() {
        assertThatThrownBy(() -> Limit.of(-1, 10))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A limit must be 0 or more, but is -1.");
        assertThatThrownBy(() -> Limit.of(400, -5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The variance must be 0 or more, but is -5.");
    }

    @Test
    void theLimitThatBreaksIsNamed() {
        Limit limit = Limit.of(400, 10);

        assertThat(limit.describe(Severity.WARN)).isEqualTo("the soft limit is 400");
        assertThat(limit.describe(Severity.FAIL)).isEqualTo("the hard limit is 440");
    }

    @Test
    void oneVarianceCoversBothDimensions() {
        assertThat(Dimensions.of(120, 400, 10))
                .isEqualTo(new Dimensions(new Limit(120, 132), new Limit(400, 440)));
    }
}
