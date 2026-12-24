package io.github.vrooyenjs.filedimension;

import io.github.vrooyenjs.filedimension.read.FileSize;
import io.github.vrooyenjs.filedimension.read.GitIgnore;
import io.github.vrooyenjs.filedimension.rule.Dimensions;
import io.github.vrooyenjs.filedimension.rule.Finding;
import io.github.vrooyenjs.filedimension.rule.Severity;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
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
            hardBreaks = check(root.toPath(), Dimensions.of(x, y, variance));
        } catch (IOException | IllegalArgumentException e) {
            throw new MojoExecutionException(
                    "The file dimension check cannot run: " + e.getMessage(), e);
        }
        if (hardBreaks > 0) {
            throw new MojoFailureException(
                    "File breaks over a hard limit: " + hardBreaks + ". Each is listed above.");
        }
    }

    /**
     * Checks the files of a folder, and logs each break.
     *
     * @param folder the folder
     * @param limits the limits
     * @return the count of hard breaks
     * @throws IOException if a file cannot be read
     */
    private long check(Path folder, Dimensions limits) throws IOException {
        long checked = 0;
        long hardBreaks = 0;
        long softBreaks = 0;
        for (Path file : GitIgnore.of(folder).files(folder)) {
            Optional<FileSize> size = FileSize.read(file);
            if (size.isEmpty()) {
                continue;
            }
            checked++;
            for (Finding finding : limits.check(size.get())) {
                String line = nameOf(folder.relativize(file), finding.line()) + finding.why();
                if (finding.severity() == Severity.FAIL) {
                    getLog().error(line);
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
