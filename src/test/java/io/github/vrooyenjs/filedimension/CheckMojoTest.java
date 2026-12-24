package io.github.vrooyenjs.filedimension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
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

    /**
     * Makes the limits of a file type.
     *
     * @param type the type
     * @param x the width, or null
     * @param y the count of lines, or null
     * @return the limits
     */
    private static FileTypeLimits limits(String type, Integer x, Integer y) {
        FileTypeLimits limits = new FileTypeLimits();
        limits.type = type;
        limits.x = x;
        limits.y = y;
        return limits;
    }

    @Test
    void withoutFailOnViolationAHardBreakIsAWarning() throws Exception {
        write(A_JAVA, "a".repeat(133));
        mojo.failOnViolation = false;

        mojo.execute();

        assertThat(log.lines)
                .containsExactly(
                        "WARN src/A.java:1 is 133 characters wide; the hard limit is 132.",
                        "INFO Checked files: 1. Soft breaks: 0. Hard breaks: 1.");
    }

    @Test
    void aFileTypeHasItsOwnLimitsOverThoseOfTheGoal() throws Exception {
        write("a.md", "a".repeat(131) + "\n".repeat(11));
        write("b.SQL", "a".repeat(500) + "\n".repeat(401));
        mojo.fileTypes = List.of(limits("txt, .MD", null, 10), limits("sql", 0, null));

        mojo.execute();

        assertThat(log.lines)
                .containsExactly(
                        "WARN a.md:1 is 131 characters wide; the soft limit is 120.",
                        "WARN a.md has 11 lines; the soft limit is 10.",
                        "WARN b.SQL has 401 lines; the soft limit is 400.",
                        "INFO Checked files: 2. Soft breaks: 3. Hard breaks: 0.");
    }

    @Test
    void aFileTypeWithNoTypeStopsTheCheck() {
        for (String type : Arrays.asList(null, " , ")) {
            mojo.fileTypes = List.of(limits(type, 1, 1));

            assertThatThrownBy(mojo::execute)
                    .isInstanceOf(MojoExecutionException.class)
                    .hasMessageEndingWith("Each <fileType> needs a <type>, such as md.");
        }
    }

    @Test
    void anExcludedFileIsNotChecked() throws Exception {
        write(A_JAVA, "a".repeat(500));
        mojo.excludes = Arrays.asList(null, "src/");

        mojo.execute();

        assertThat(log.lines)
                .containsExactly("INFO Checked files: 0. Soft breaks: 0. Hard breaks: 0.");
    }
}
