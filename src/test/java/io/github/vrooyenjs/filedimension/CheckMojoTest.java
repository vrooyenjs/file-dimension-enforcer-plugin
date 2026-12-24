package io.github.vrooyenjs.filedimension;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.apache.maven.plugin.logging.SystemStreamLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Covers how the check goal runs and what it logs. */
class CheckMojoTest {

    /** A log that keeps its lines, each with its level. */
    private static final class KeptLog extends SystemStreamLog {

        /** The lines, in order. */
        private final List<String> lines = new ArrayList<>();

        @Override
        public void info(CharSequence content) {
            lines.add("INFO " + content);
        }

        @Override
        public void warn(CharSequence content) {
            lines.add("WARN " + content);
        }
    }

    /** The log of the goal. */
    private final KeptLog log = new KeptLog();

    /** The goal. */
    private final CheckMojo mojo = new CheckMojo();

    /** Points the goal at the log. */
    @BeforeEach
    void setUp() {
        mojo.setLog(log);
    }

    @Test
    void aSkippedCheckSaysSo() {
        mojo.skip = true;

        mojo.execute();

        assertThat(log.lines).containsExactly("INFO File dimension check skipped.");
    }

    @Test
    void theCheckSaysThatItMeasuresNothing() {
        mojo.execute();

        assertThat(log.lines)
                .containsExactly("WARN The file dimension check measures nothing yet.");
    }
}
