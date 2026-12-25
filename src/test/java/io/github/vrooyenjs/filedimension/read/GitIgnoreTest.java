package io.github.vrooyenjs.filedimension.read;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Covers the rules of a {@code .gitignore} file, with lines like those of the root one. */
class GitIgnoreTest {

    /** Rules with each kind of line that the root file uses. */
    private static final GitIgnore RULES =
            GitIgnore.parse(
                    List.of(
                            "# A comment",
                            "",
                            "target/",
                            "!**/src/main/**/target/",
                            ".idea/*",
                            "*.iml",
                            "/nbproject/private/",
                            "build/"));

    /** The name of the file that holds the rules. */
    private static final String GITIGNORE = ".gitignore";

    /** The name of a file that git does not ignore. */
    private static final String POM = "pom.xml";

    @TempDir private Path root;

    @Test
    void aFolderRuleMatchesAtAnyDepthButNotAFile() {
        assertThat(RULES.ignores("target", true)).isTrue();
        assertThat(RULES.ignores("game/target", true)).isTrue();
        assertThat(RULES.ignores("build", false)).isFalse();
    }

    @Test
    void aNegatedRuleIncludesAPathAgain() {
        assertThat(RULES.ignores("game/src/main/java/target", true)).isFalse();
    }

    @Test
    void starsMatchWithinOneName() {
        assertThat(RULES.ignores(".idea/workspace.xml", false)).isTrue();
        assertThat(RULES.ignores(".idea", true)).isFalse();
        assertThat(RULES.ignores("game/game.iml", false)).isTrue();
        assertThat(RULES.ignores("game/pom.xml", false)).isFalse();
    }

    @Test
    void aSlashAnchorsARuleToTheRoot() {
        assertThat(RULES.ignores("nbproject/private", true)).isTrue();
        assertThat(RULES.ignores("game/nbproject/private", true)).isFalse();
    }

    @Test
    void theFilesAreThoseGitDoesNotIgnore() throws IOException {
        Files.writeString(root.resolve(GITIGNORE), "target/\n*.log\n");
        Files.createDirectories(root.resolve("game/target"));
        Files.createDirectories(root.resolve(".git"));
        Files.writeString(root.resolve("game/target/a.xml"), "");
        Files.writeString(root.resolve(".git/config"), "");
        Files.writeString(root.resolve("game/b.log"), "");
        Files.writeString(root.resolve("game/pom.xml"), "");

        assertThat(GitIgnore.of(root, List.of()).files(root))
                .containsExactly(root.resolve(GITIGNORE), root.resolve("game/pom.xml"));
    }

    @Test
    void aFolderWithNoFileHasNoRules() throws IOException {
        assertThat(GitIgnore.of(root, List.of()).ignores("target", true)).isFalse();
    }

    @Test
    void anEmojiIsOneCharacter() {
        String emoji = "\uD83D\uDE00";

        assertThat(GitIgnore.parse(List.of(emoji + ".md")).ignores(emoji + ".md", false)).isTrue();
        assertThat(GitIgnore.parse(List.of("[" + emoji + "]")).ignores(emoji, false)).isTrue();
    }

    @Test
    void aTabAtTheEndOfARuleStays() {
        GitIgnore rules = GitIgnore.parse(List.of("a\t"));

        assertThat(rules.ignores("a\t", false)).isTrue();
        assertThat(rules.ignores("a", false)).isFalse();
    }

    @Test
    void aByteOrderMarkIsNotPartOfTheFirstRule() throws IOException {
        Files.writeString(root.resolve(GITIGNORE), "\uFEFFtarget/\r\n*.log\r\n");

        GitIgnore rules = GitIgnore.of(root, List.of());

        assertThat(rules.ignores("target", true)).isTrue();
        assertThat(rules.ignores("a.log", false)).isTrue();
    }

    @Test
    void aFileThatIsNotUtf8IsReadAsLatin1() throws IOException {
        Files.writeString(
                root.resolve(GITIGNORE), "# caf\u00E9\n*.log\n", StandardCharsets.ISO_8859_1);

        assertThat(GitIgnore.of(root, List.of()).ignores("a.log", false)).isTrue();
    }

    @Test
    void theGitFileOfAWorktreeOrSubmoduleIsSkipped() throws IOException {
        Files.createDirectories(root.resolve("module"));
        Files.writeString(root.resolve(".git"), "gitdir: /a/b");
        Files.writeString(root.resolve("module/.git"), "gitdir: ../.git/modules/module");
        Files.writeString(root.resolve(POM), "");

        assertThat(GitIgnore.of(root, List.of()).files(root)).containsExactly(root.resolve(POM));
    }

    /**
     * Runs a program of the system and waits for it.
     *
     * @param command the program and its arguments
     * @throws Exception if it cannot run
     */
    private static void run(String... command) throws Exception {
        Process process =
                new ProcessBuilder(command)
                        .redirectErrorStream(true)
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .start();
        assertThat(process.waitFor()).isZero();
    }

    /**
     * Lets nobody list a folder, or lets its owner list it again.
     *
     * @param folder the folder
     * @param locked true to lock it
     * @throws Exception if its rights cannot be changed
     */
    private static void lock(Path folder, boolean locked) throws Exception {
        String name = folder.toString();
        if (!OS.WINDOWS.isCurrentOs()) {
            run("chmod", locked ? "000" : "700", name);
        } else if (locked) {
            // S-1-1-0 is "Everyone", whose name differs by language.
            run("icacls", name, "/deny", "*S-1-1-0:(RD)");
        } else {
            run("icacls", name, "/remove:d", "*S-1-1-0");
        }
    }

    @Test
    void aFolderThatCannotBeReadStopsTheCheckUnlessItIsIgnored() throws Exception {
        Path folder = Files.createDirectories(root.resolve("data"));
        Files.writeString(root.resolve(POM), "");
        lock(folder, true);
        try {
            assumeFalse(Files.isReadable(folder), "This user can read any folder.");

            assertThat(GitIgnore.parse(List.of("data/")).files(root))
                    .containsExactly(root.resolve(POM));
            assertThatThrownBy(() -> GitIgnore.parse(List.of()).files(root))
                    .isInstanceOf(AccessDeniedException.class);
        } finally {
            lock(folder, false);
        }
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            quoteCharacter = '"',
            textBlock =
                    """
                    *.py[cod]   | a/b.pyc  | true
                    *.py[cod]   | b.py     | false
                    *.py[cod]   | b.pyx    | false
                    [Bb]in      | Bin      | true
                    v[0-9]      | v7       | true
                    v[0-9]      | vx       | false
                    v[!0-9]     | vx       | true
                    v[^0-9]     | v7       | false
                    a[!b]c      | a/c      | false
                    a[+-0]c     | a/c      | false
                    a[]]        | a]       | true
                    a[b-]       | a-       | true
                    a[\\]b]     | a]       | true
                    a[&&b]      | a&       | true
                    a[z-a]      | am       | false
                    a[!z-a]     | am       | true
                    a[b         | a[b      | false
                    a[b         | ab       | false
                    \\#x        | #x       | true
                    \\!x        | !x       | true
                    a\\*        | a*       | true
                    a\\*        | ab       | false
                    a\\[b]      | a[b]     | true
                    a\\         | a\\      | false
                    a.b         | axb      | false
                    a/**/b      | a/c/d/b  | true
                    a/**        | a/c/d    | true
                    a?c         | a/c      | false
                    a**b        | axb      | true
                    a**b        | ax/yb    | false
                    d/**b       | d/xb     | true
                    d/**b       | d/e/b    | false
                    a/***/b     | a/b      | true
                    a/***/b     | a/c/d/b  | true
                    **          | a/b      | true
                    v[[:digit:]]    | v7   | true
                    v[[:digit:]]    | vd   | false
                    v[![:digit:]_]  | vx   | true
                    v[![:digit:]_]  | v7   | false
                    v[[:alpha:]0-3] | v2   | true
                    v[[:nope:]]     | vn   | false
                    v[[:x]          | v:   | true
                    """)
    void aGlobMatchesTheFilesThatGitMatches(String rule, String path, boolean ignored) {
        assertThat(GitIgnore.parse(List.of(rule)).ignores(path, false)).isEqualTo(ignored);
    }

    @Test
    void anEscapedSpaceAtTheEndOfARuleStays() {
        GitIgnore rules = GitIgnore.parse(List.of("a\\  ", "b  ", "c\\\\ "));
        assertThat(rules.ignores("a ", false)).isTrue();
        assertThat(rules.ignores("a", false)).isFalse();
        assertThat(rules.ignores("b", false)).isTrue();
        assertThat(rules.ignores("c\\", false)).isTrue();
    }

    /**
     * Makes a symbolic link, or skips the test where the system does not allow one.
     *
     * @param link the link
     * @param target what it points to
     */
    private static void link(Path link, Path target) {
        try {
            Files.createSymbolicLink(link, target);
        } catch (IOException e) {
            assumeTrue(false, "This system does not allow symbolic links: " + e.getMessage());
        }
    }

    @Test
    void symbolicLinksAreNotFollowed(@TempDir Path outside) throws IOException {
        Files.writeString(outside.resolve("secret.txt"), "secret");
        Files.writeString(root.resolve(POM), "");
        link(root.resolve("A.java"), outside.resolve("secret.txt"));
        link(root.resolve("folder"), outside);

        assertThat(GitIgnore.of(root, List.of()).files(root)).containsExactly(root.resolve(POM));
    }

    @Test
    void aRootThatIsALinkIsRead(@TempDir Path outside) throws IOException {
        Files.writeString(outside.resolve(POM), "");
        Path project = root.resolve("project");
        link(project, outside);

        assertThat(GitIgnore.of(project, List.of()).files(project))
                .containsExactly(project.resolve(POM));
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void aJunctionOutOfTheRootIsNotEntered(@TempDir Path outside) throws Exception {
        Files.writeString(outside.resolve("secret.txt"), "secret");
        Files.writeString(root.resolve(POM), "");
        run("cmd", "/c", "mklink", "/J", root.resolve("folder").toString(), outside.toString());

        assertThat(GitIgnore.of(root, List.of()).files(root)).containsExactly(root.resolve(POM));
    }
}
