package io.github.vrooyenjs.filedimension.read;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Covers which files of a project are checked, and what type each one has. */
class ProjectFilesTest {

    @TempDir private Path root;

    /**
     * Makes a project with an ignored file, a generated one and two others.
     *
     * @throws IOException if a file cannot be written
     */
    @BeforeEach
    void setUp() throws IOException {
        Files.writeString(root.resolve(".gitignore"), "*.log\n.gitignore\n");
        for (String name : List.of("a.log", "yarn.lock", "a.md", "b.md")) {
            Files.writeString(root.resolve(name), "");
        }
    }

    @Test
    void ignoredAndGeneratedFilesAreSkipped() throws IOException {
        assertThat(ProjectFiles.list(root, List.of()))
                .containsExactly(root.resolve("a.md"), root.resolve("b.md"));
    }

    @Test
    void anExcludeSkipsAFileOrIncludesAGeneratedOne() throws IOException {
        assertThat(ProjectFiles.list(root, List.of("/a.md", "!yarn.lock")))
                .containsExactly(root.resolve("b.md"), root.resolve("yarn.lock"));
    }

    @Test
    void theTypeIsTheNameAfterTheLastDotInLowerCase() {
        assertThat(ProjectFiles.typeOf(Path.of("docs/README.MD"))).isEqualTo("md");
        assertThat(ProjectFiles.typeOf(Path.of("a.min.js"))).isEqualTo("js");
        assertThat(ProjectFiles.typeOf(Path.of("Dockerfile"))).isEqualTo("dockerfile");
    }
}
