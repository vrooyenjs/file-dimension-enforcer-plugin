package io.github.vrooyenjs.filedimension.rule;

/**
 * A break of a limit by one file.
 *
 * @param line the line it is about, from 1; 0 if it is about the whole file
 * @param severity whether it warns or fails the build
 * @param why what is wrong, for example {@code has 412 lines; the soft limit is 400.}
 */
public record Finding(int line, Severity severity, String why) {}
