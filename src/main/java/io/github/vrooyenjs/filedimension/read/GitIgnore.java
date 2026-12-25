package io.github.vrooyenjs.filedimension.read;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The rules of the root {@code .gitignore} file, so that the check reads the same files as git. It
 * reads comments, {@code !}, a trailing or leading {@code /}, {@code *}, {@code ?}, {@code **},
 * classes such as {@code [a-c]} and backslash escapes; {@code .git} is always skipped.
 */
public final class GitIgnore {

    /** The spaces at the end of a line. */
    private static final Pattern END_SPACE = Pattern.compile(" +$");

    /** The rules, in the order of the file: the last rule that matches a path decides. */
    private final List<Rule> rules;

    /**
     * Holds the rules.
     *
     * @param rules the rules, in the order of the file
     */
    private GitIgnore(List<Rule> rules) {
        this.rules = List.copyOf(rules);
    }

    /**
     * One line of the file.
     *
     * @param pattern the paths it matches, from the root, with {@code /}
     * @param negated true if the line starts with {@code !}, which includes the path again
     * @param foldersOnly true if the line ends with {@code /}
     */
    private record Rule(Pattern pattern, boolean negated, boolean foldersOnly) {}

    /**
     * The rules of the {@code .gitignore} file in a folder, then more rules. The file adds none if
     * it does not exist or is a link.
     *
     * @param root the folder
     * @param more the lines of the other rules
     * @return the rules
     * @throws IOException if the file cannot be read
     */
    public static GitIgnore of(Path root, List<String> more) throws IOException {
        Path file = root.resolve(".gitignore");
        boolean read = Files.exists(file) && !Files.isSymbolicLink(file);
        List<String> lines = new ArrayList<>();
        if (read) {
            FileSize.textOf(Files.readAllBytes(file)).lines().forEach(lines::add);
        }
        lines.addAll(more);
        return parse(lines);
    }

    /**
     * The rules of the lines of a {@code .gitignore} file.
     *
     * @param lines the lines
     * @return the rules
     */
    public static GitIgnore parse(List<String> lines) {
        List<Rule> rules = new ArrayList<>();
        for (String raw : lines) {
            String line = withoutEndSpace(raw);
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            boolean negated = line.startsWith("!");
            String glob = negated ? line.substring(1) : line;
            boolean foldersOnly = glob.endsWith("/");
            glob = foldersOnly ? glob.substring(0, glob.length() - 1) : glob;
            boolean anchored = glob.contains("/");
            glob = glob.startsWith("/") ? glob.substring(1) : glob;
            String regex = (anchored ? "" : "(?:.*/)?") + Glob.regexOf(glob);
            rules.add(new Rule(Pattern.compile(regex), negated, foldersOnly));
        }
        return new GitIgnore(rules);
    }

    /**
     * A line without the spaces at its end. A space after a backslash stays, and so does a tab.
     *
     * @param raw the line
     * @return the rule on it
     */
    private static String withoutEndSpace(String raw) {
        String line = END_SPACE.matcher(raw).replaceFirst("");
        int slashes = line.length();
        while (slashes > 0 && line.charAt(slashes - 1) == Glob.BACKSLASH) {
            slashes--;
        }
        boolean escaped = (line.length() - slashes) % 2 != 0 && line.length() < raw.length();
        return escaped ? raw.substring(0, line.length() + 1) : line;
    }

    /**
     * Whether git ignores a path.
     *
     * @param path the path from the root, with {@code /}
     * @param folder true if the path is a folder
     * @return true if the last rule that matches it ignores it
     */
    public boolean ignores(String path, boolean folder) {
        boolean ignored = false;
        for (Rule rule : rules) {
            if ((folder || !rule.foldersOnly()) && rule.pattern().matcher(path).matches()) {
                ignored = !rule.negated();
            }
        }
        return ignored;
    }

    /**
     * Whether the check skips a path: git ignores it, or it is git's own. In a worktree or a
     * submodule, {@code .git} is a file.
     *
     * @param path the path from the root, with {@code /}
     * @param folder true if the path is a folder
     * @return true to skip it
     */
    private boolean skips(String path, boolean folder) {
        return path.equals(".git") || path.endsWith("/.git") || ignores(path, folder);
    }

    /**
     * The files under a root that git does not ignore. An ignored folder is not entered, and a link
     * is not followed, so that no file outside the root is read. The root itself may be a link.
     *
     * @param root the root, which holds the {@code .gitignore} file
     * @return the files, sorted
     * @throws IOException if a folder cannot be read
     */
    public List<Path> files(Path root) throws IOException {
        List<Path> files = new ArrayList<>();
        Path real = root.toRealPath();
        Files.walkFileTree(
                real,
                new SimpleFileVisitor<>() {
                    @Override
                    public FileVisitResult preVisitDirectory(
                            Path folder, BasicFileAttributes attributes) throws IOException {
                        String path = pathOf(real, folder);
                        boolean skipped =
                                !path.isEmpty() && skips(path, true)
                                        || !folder.toRealPath().startsWith(real);
                        return skipped ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                        String path = pathOf(real, file);
                        if (!attributes.isSymbolicLink() && !skips(path, false)) {
                            files.add(root.resolve(path));
                        }
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFileFailed(Path file, IOException e)
                            throws IOException {
                        // A folder that cannot be opened comes here before its rules are read.
                        if (skips(pathOf(real, file), true)) {
                            return FileVisitResult.CONTINUE;
                        }
                        throw e;
                    }
                });
        files.sort(null);
        return files;
    }

    /**
     * A path from the root, with {@code /}.
     *
     * @param root the root
     * @param path the path
     * @return for example {@code game/pom.xml}; empty for the root
     */
    private static String pathOf(Path root, Path path) {
        return root.relativize(path).toString().replace('\\', '/');
    }
}
