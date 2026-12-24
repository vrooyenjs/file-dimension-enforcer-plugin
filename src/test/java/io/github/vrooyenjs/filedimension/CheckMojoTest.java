package io.github.vrooyenjs.filedimension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugin.logging.SystemStreamLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Covers how the check goal runs: what it logs, and when it fails the build. */
class CheckMojoTest {

    /** The name of the file of most tests. */
    private static final String A_JAVA = "src/A.java";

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

        @Override
        public void error(CharSequence content) {
            lines.add("ERROR " + content);
        }
    }

    @TempDir private Path root;

    /** The log of the goal. */
    private final KeptLog log = new KeptLog();

    /** The goal, set to check the root. */
    private final CheckMojo mojo = new CheckMojo();

    /** Points the goal at the root and the log. */
    @BeforeEach
    void setUp() {
        mojo.setLog(log);
        mojo.root = root.toFile();
    }

    /**
     * Writes a file under the root.
     *
     * @param name its name
     * @param text its text
     * @throws IOException if it cannot be written
     */
    private void write(String name, String text) throws IOException {
        Path file = root.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    @Test
    void aSkippedCheckSaysSo() throws Exception {
        mojo.skip = true;

        mojo.execute();

        assertThat(log.lines).containsExactly("INFO File dimension check skipped.");
    }

    @Test
    void aFileAtTheSoftLimitsPasses() throws Exception {
        write(A_JAVA, ("a".repeat(120) + "\n").repeat(400));

        mojo.execute();

        assertThat(log.lines)
                .containsExactly("INFO Checked files: 1. Soft breaks: 0. Hard breaks: 0.");
    }

    @Test
    void aFileAtTheHardLimitsOnlyWarns() throws Exception {
        write(A_JAVA, "\n".repeat(439) + "a".repeat(132));

        mojo.execute();

        assertThat(log.lines)
                .containsExactly(
                        "WARN src/A.java:440 is 132 characters wide; the soft limit is 120.",
                        "WARN src/A.java has 440 lines; the soft limit is 400.",
                        "INFO Checked files: 1. Soft breaks: 2. Hard breaks: 0.");
    }

    @Test
    void eachHardBreakIsListedBeforeTheBuildFails() throws IOException {
        write(A_JAVA, "a".repeat(133));
        write("src/B.java", "\n".repeat(441));

        assertThatThrownBy(mojo::execute)
                .isInstanceOf(MojoFailureException.class)
                .hasMessage("File breaks over a hard limit: 2. Each is listed above.");
        assertThat(log.lines)
                .containsExactly(
                        "ERROR src/A.java:1 is 133 characters wide; the hard limit is 132.",
                        "ERROR src/B.java has 441 lines; the hard limit is 440.",
                        "INFO Checked files: 2. Soft breaks: 0. Hard breaks: 2.");
    }

    @Test
    void aBinaryFileIsNotChecked() throws Exception {
        write("a.png", "\0" + "\n".repeat(500));

        mojo.execute();

        assertThat(log.lines)
                .containsExactly("INFO Checked files: 0. Soft breaks: 0. Hard breaks: 0.");
    }

    @Test
    void aWrongSettingStopsTheCheck() {
        mojo.variance = -1;

        assertThatThrownBy(mojo::execute)
                .isInstanceOf(MojoExecutionException.class)
                .hasMessage(
                        "The file dimension check cannot run: "
                                + "The variance must be 0 or more, but is -1.");
    }
}
