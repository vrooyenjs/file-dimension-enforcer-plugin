package io.github.vrooyenjs.filedimension.rule;

/** What a break of a limit does to the build. */
public enum Severity {
    /** Logs a warning; the build goes on. */
    WARN,
    /** Fails the build. */
    FAIL
}
