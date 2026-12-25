package io.github.vrooyenjs.filedimension.read;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * The size of a text file. The width of a line counts characters, not bytes, so an emoji is one
 * wide. A tab goes on to the next tab stop.
 *
 * @param width the width of the widest line; 0 for an empty file
 * @param widestLine the number of the first line that wide, from 1; 0 for an empty file
 * @param lines how many lines it has; a last line with no line end counts
 */
public record FileSize(int width, int widestLine, int lines) {

    /** How many bytes at the start of a file show whether it is binary, as in git. */
    private static final int START = 8000;

    /** How many characters apart the tab stops are. */
    private static final int TAB = 4;

    /** The byte order mark, which is not counted at the start of a file. */
    private static final String BYTE_ORDER_MARK = "\uFEFF";

    /**
     * Reads and measures a file.
     *
     * @param file the file
     * @return its size, or empty if it is binary: a byte near its start is zero
     * @throws IOException if it cannot be read
     */
    public static Optional<FileSize> read(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            byte[] start = in.readNBytes(START);
            for (byte b : start) {
                if (b == 0) {
                    return Optional.empty();
                }
            }
        }
        return Optional.of(of(textOf(Files.readAllBytes(file))));
    }

    /**
     * Decodes text, as UTF-8 if it is valid UTF-8 and else as ISO-8859-1, which reads any bytes. A
     * byte order mark at its start is left out.
     *
     * @param bytes the bytes
     * @return the text
     */
    static String textOf(byte[] bytes) {
        try {
            String text =
                    StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            return text.startsWith(BYTE_ORDER_MARK) ? text.substring(1) : text;
        } catch (CharacterCodingException e) {
            return new String(bytes, StandardCharsets.ISO_8859_1);
        }
    }

    /**
     * Measures a text. A line ends at {@code \n}, {@code \r\n} or {@code \r}.
     *
     * @param text the text
     * @return its size
     */
    static FileSize of(String text) {
        int width = 0;
        int widestLine = 0;
        int lines = 0;
        for (String line : (Iterable<String>) text.lines()::iterator) {
            lines++;
            int columns = widthOf(line);
            if (columns > width || lines == 1) {
                width = columns;
                widestLine = lines;
            }
        }
        return new FileSize(width, widestLine, lines);
    }

    /**
     * Measures a line.
     *
     * @param line the line, with no line end
     * @return its width
     */
    private static int widthOf(String line) {
        int column = 0;
        int at = 0;
        while (at < line.length()) {
            int c = line.codePointAt(at);
            at += Character.charCount(c);
            column += c == '\t' ? TAB - column % TAB : 1;
        }
        return column;
    }
}
