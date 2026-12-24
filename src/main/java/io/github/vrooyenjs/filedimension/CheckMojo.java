package io.github.vrooyenjs.filedimension;

import io.github.vrooyenjs.filedimension.read.FileSize;
import io.github.vrooyenjs.filedimension.read.ProjectFiles;
import io.github.vrooyenjs.filedimension.rule.Dimensions;
import io.github.vrooyenjs.filedimension.rule.Finding;
import io.github.vrooyenjs.filedimension.rule.Severity;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;

/**
 * Checks how wide and how long the files of the project are. It logs each soft break as a warning,
 * and lists each hard break before it fails the build.
 */
@Mojo(name = "check", defaultPhase = LifecyclePhase.VALIDATE, threadSafe = true)
public class CheckMojo extends AbstractMojo {

    /** True to skip the check. */
    @Parameter(property = "file-dimension-enforcer.skip", defaultValue = "false")
    boolean skip;

    /** True to fail the build on a hard break; false to log it as a warning. */
    @Parameter(property = "file-dimension-enforcer.failOnViolation", defaultValue = "true")
    boolean failOnViolation = true;

    /** The folder to check, which holds the {@code .gitignore} file. */
    @Parameter(defaultValue = "${project.basedir}", required = true)
    File root;

    /** How many characters wide a file may be before a warning; 0 for no limit. */
    @Parameter(property = "file-dimension-enforcer.x", defaultValue = "120")
    int x = 120;

    /** How many lines a file may have before a warning; 0 for no limit. */
    @Parameter(property = "file-dimension-enforcer.y", defaultValue = "400")
    int y = 400;

    /**
     * How many percent the hard limits, which fail the build, are above {@code x} and {@code y}.
     */
    @Parameter(property = "file-dimension-enforcer.variance", defaultValue = "10")
    int variance = 10;

    /** The limits of some file types, over {@code x} and {@code y}. */
    @Parameter List<FileTypeLimits> fileTypes;

    /** More files to skip, as lines of a {@code .gitignore}: for example {@code docs/api/}. */
    @Parameter List<String> excludes;

    /** Makes the goal; Maven sets its parameters. */
    public CheckMojo() {
        super();
    }

    /**
     * Checks the files, or says that the check is skipped.
     *
     * @throws MojoExecutionException if a setting is wrong or a file cannot be read
     * @throws MojoFailureException if a file breaks a hard limit
     */
    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("File dimension check skipped.");
            return;
        }
        long hardBreaks;
        try {
            hardBreaks = check(root.toPath());
        } catch (IOException | IllegalArgumentException e) {
            throw new MojoExecutionException(
                    "The file dimension check cannot run: " + e.getMessage(), e);
        }
        if (hardBreaks > 0 && failOnViolation) {
            throw new MojoFailureException(
                    "File breaks over a hard limit: " + hardBreaks + ". Each is listed above.");
        }
    }

    /**
     * Checks the files of a folder, and logs each break.
     *
     * @param folder the folder
     * @return the count of hard breaks
     * @throws IOException if a file cannot be read
     * @throws IllegalArgumentException if a setting is wrong
     */
    private long check(Path folder) throws IOException {
        Dimensions limits = Dimensions.of(x, y, variance);
        Map<String, Dimensions> byType = limitsByType();
        Consumer<CharSequence> fail = failOnViolation ? getLog()::error : getLog()::warn;
        long checked = 0;
        long hardBreaks = 0;
        long softBreaks = 0;
        for (Path file : ProjectFiles.list(folder, allExcludes())) {
            Optional<FileSize> size = FileSize.read(file);
            if (size.isEmpty()) {
                continue;
            }
            checked++;
            Dimensions own = byType.getOrDefault(ProjectFiles.typeOf(file), limits);
            for (Finding finding : own.check(size.get())) {
                String line = nameOf(folder.relativize(file), finding.line()) + finding.why();
                if (finding.severity() == Severity.FAIL) {
                    fail.accept(line);
                    hardBreaks++;
                } else {
                    getLog().warn(line);
                    softBreaks++;
                }
            }
        }
        getLog().info(
                        "Checked files: "
                                + checked
                                + ". Soft breaks: "
                                + softBreaks
                                + ". Hard breaks: "
                                + hardBreaks
                                + ".");
        return hardBreaks;
    }

    /**
     * Reads the limits of each file type in {@code fileTypes}.
     *
     * @return the limits, by type
     * @throws IllegalArgumentException if a setting is wrong
     */
    private Map<String, Dimensions> limitsByType() {
        Map<String, Dimensions> byType = new HashMap<>();
        for (FileTypeLimits set : fileTypes == null ? List.<FileTypeLimits>of() : fileTypes) {
            int width = set.x == null ? x : set.x;
            int lines = set.y == null ? y : set.y;
            Dimensions limits = Dimensions.of(width, lines, variance);
            set.types().forEach(type -> byType.put(type, limits));
        }
        return byType;
    }

    /**
     * Reads the excludes. An empty element in the POM is null, so it is left out.
     *
     * @return the lines
     */
    private List<String> allExcludes() {
        return excludes == null ? List.of() : excludes.stream().filter(Objects::nonNull).toList();
    }

    /**
     * Names the place of a break, with {@code /} on each system.
     *
     * @param path the path from the root
     * @param line the line, or 0 for the whole file
     * @return the name and a space, for example {@code src/A.java:7 }
     */
    private static String nameOf(Path path, int line) {
        return path.toString().replace('\\', '/') + (line > 0 ? ":" + line : "") + " ";
    }
}
