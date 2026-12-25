package io.github.vrooyenjs.filedimension.read;

import java.util.Map;

/**
 * Turns a glob of a {@code .gitignore} file into a regular expression. A name {@code **} stands for
 * any folders, and {@code *}, {@code ?} and a class such as {@code [a-c]} match within one name. A
 * backslash takes the next character as it is.
 */
final class Glob {

    /** A backslash, which escapes the next character. */
    static final char BACKSLASH = '\\';

    /** An expression that matches nothing, for a glob that git finds invalid. */
    private static final String NOTHING = "(?!)";

    /** The named classes that git knows, as regular expressions. */
    private static final Map<String, String> NAMED =
            Map.ofEntries(
                    Map.entry(":alnum:", "\\p{Alnum}"),
                    Map.entry(":alpha:", "\\p{Alpha}"),
                    Map.entry(":blank:", "\\p{Blank}"),
                    Map.entry(":cntrl:", "\\p{Cntrl}"),
                    Map.entry(":digit:", "\\p{Digit}"),
                    Map.entry(":graph:", "\\p{Graph}"),
                    Map.entry(":lower:", "\\p{Lower}"),
                    Map.entry(":print:", "\\p{Print}"),
                    Map.entry(":punct:", "\\p{Punct}"),
                    Map.entry(":space:", "\\p{Space}"),
                    Map.entry(":upper:", "\\p{Upper}"),
                    Map.entry(":xdigit:", "\\p{XDigit}"));

    /** The glob. */
    private final String text;

    /** The next character to read. */
    private int at;

    /**
     * Starts at the first character of a glob.
     *
     * @param text the glob
     */
    private Glob(String text) {
        this.text = text;
    }

    /**
     * A glob as a regular expression.
     *
     * @param text the glob
     * @return the regular expression
     */
    static String regexOf(String text) {
        Glob glob = new Glob(text);
        StringBuilder regex = new StringBuilder();
        while (glob.at < text.length()) {
            regex.append(glob.next());
        }
        return regex.toString();
    }

    /**
     * Reads one part of the glob.
     *
     * @return its regular expression
     */
    private String next() {
        int c = text.codePointAt(at);
        if (c == BACKSLASH && at + 1 < text.length()) {
            return literal(member());
        }
        at += Character.charCount(c);
        return switch (c) {
            case '*' -> stars();
            case '?' -> "[^/]";
            case '[' -> characterClass();
            case BACKSLASH -> NOTHING;
            default -> literal(c);
        };
    }

    /**
     * Reads a run of stars, after its first one. Two or more that fill the place of a whole name
     * stand for any folders; others match within one name, as one star does.
     *
     * @return their regular expression
     */
    private String stars() {
        int from = at - 1;
        while (text.startsWith("*", at)) {
            at++;
        }
        boolean starts = from == 0 || text.charAt(from - 1) == '/';
        boolean ends = at == text.length() || text.charAt(at) == '/';
        if (at - from == 1 || !starts || !ends) {
            return "[^/]*";
        }
        if (at == text.length()) {
            return ".*";
        }
        at++;
        return "(?:.*/)?";
    }

    /**
     * Reads a class such as {@code [a-c]} or {@code [!a]}, after its first bracket. A closing
     * bracket that comes first is one of its characters. A class with no end matches nothing.
     *
     * @return its regular expression
     */
    private String characterClass() {
        boolean negated = text.startsWith("!", at) || text.startsWith("^", at);
        at += negated ? 1 : 0;
        StringBuilder members = new StringBuilder();
        int first = at;
        while (at < text.length() && (at == first || text.charAt(at) != ']')) {
            String name = className();
            if (name.isEmpty()) {
                members.append(range());
            } else if (NAMED.containsKey(name)) {
                members.append(NAMED.get(name));
            } else {
                return NOTHING;
            }
        }
        if (at >= text.length()) {
            return NOTHING;
        }
        at++;
        if (negated) {
            return "[^/" + members + "]";
        }
        return members.isEmpty() ? NOTHING : "(?!/)[" + members + "]";
    }

    /**
     * Reads a named class such as {@code [:digit:]}, if one comes next.
     *
     * @return its name with the colons, or empty if none comes next
     */
    private String className() {
        int end = text.indexOf(']', at);
        if (!text.startsWith("[:", at) || end < at + 3 || text.charAt(end - 1) != ':') {
            return "";
        }
        String name = text.substring(at + 1, end);
        at = end + 1;
        return name;
    }

    /**
     * Reads one character of a class, or a range such as {@code a-c}.
     *
     * @return its regular expression; empty for a range that ends before it starts
     */
    private String range() {
        int low = member();
        int high = low;
        if (text.startsWith("-", at) && at + 1 < text.length() && text.charAt(at + 1) != ']') {
            at++;
            high = member();
        }
        return low <= high ? literal(low) + "-" + literal(high) : "";
    }

    /**
     * Reads one character of a class. A backslash takes the next one as it is.
     *
     * @return the character
     */
    private int member() {
        if (text.charAt(at) == BACKSLASH && at + 1 < text.length()) {
            at++;
        }
        int c = text.codePointAt(at);
        at += Character.charCount(c);
        return c;
    }

    /**
     * One character as a regular expression, in a class or outside one.
     *
     * @param c the character
     * @return for example {@code \x{2e}} for a dot
     */
    private static String literal(int c) {
        return String.format("\\x{%x}", c);
    }
}
