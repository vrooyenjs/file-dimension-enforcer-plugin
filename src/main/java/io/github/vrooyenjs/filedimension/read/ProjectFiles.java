package io.github.vrooyenjs.filedimension.read;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Finds the files of a project to check, and their types. */
public final class ProjectFiles {

    /** Files that a tool writes, as lines of a {@code .gitignore}. */
    private static final List<String> GENERATED =
            List.of(
                    "*.lock",
                    ".terraform.lock.hcl",
                    "package-lock.json",
                    "npm-shrinkwrap.json",
                    "pnpm-lock.yaml",
                    "go.sum",
                    "*.min.js",
                    "*.min.css",
                    "*.map",
                    "mvnw",
                    "mvnw.cmd",
                    "gradlew",
                    "gradlew.bat");

    /** Holds nothing: the class has only static methods. */
    private ProjectFiles() {}

    /**
     * Lists the files that git does not ignore, no tool writes and no exclude matches.
     *
     * @param root the project's folder, which holds its {@code .gitignore}
     * @param excludes more lines of a {@code .gitignore}; the last line that matches a file decides
     * @return the files, sorted
     * @throws IOException if a folder cannot be read
     */
    public static List<Path> list(Path root, List<String> excludes) throws IOException {
        List<String> more = new ArrayList<>(GENERATED);
        more.addAll(excludes);
        return GitIgnore.of(root, more).files(root);
    }

    /**
     * The type of a file: its name after the last dot, or its whole name if it has no dot.
     *
     * @param file the file
     * @return the type in lower case, for example {@code md} or {@code dockerfile}
     */
    public static String typeOf(Path file) {
        String name = Objects.toString(file.getFileName(), "");
        return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }
}
