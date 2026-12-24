package io.github.vrooyenjs.filedimension;

import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;

/** The goal that checks file dimensions. It measures nothing yet, and warns about that. */
@Mojo(name = "check", defaultPhase = LifecyclePhase.VALIDATE, threadSafe = true)
public class CheckMojo extends AbstractMojo {

    /** True to skip the check. */
    @Parameter(property = "file-dimension-enforcer.skip", defaultValue = "false")
    boolean skip;

    /** Makes the goal; Maven sets its parameters. */
    public CheckMojo() {
        super();
    }

    /** Says that the check is skipped, or that it measures nothing. */
    @Override
    public void execute() {
        if (skip) {
            getLog().info("File dimension check skipped.");
        } else {
            getLog().warn("The file dimension check measures nothing yet.");
        }
    }
}
