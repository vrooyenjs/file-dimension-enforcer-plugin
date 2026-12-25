package io.github.vrooyenjs.filedimension.read;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Covers how the lines of a file are counted and measured. */
class FileSizeTest {

    @TempDir private Path root;

    @Test
    void anEmptyFileHasNoLines() {
        assertThat(FileSize.of("")).isEqualTo(new FileSize(0, 0, 0));
    }

    @Test
    void aLastLineCountsWithOrWithoutALineEnd() {
        assertThat(FileSize.of("a\nb\n").lines()).isEqualTo(2);
        assertThat(FileSize.of("a\nb").lines()).isEqualTo(2);
        assertThat(FileSize.of("a\n\n").lines()).isEqualTo(2);
    }

    @Test
    void eachKindOfLineEndEndsALine() {
        assertThat(FileSize.of("a\r\nb\rc\nabc\r\n")).isEqualTo(new FileSize(3, 4, 4));
    }

    @Test
    void theWidestLineIsTheFirstOfTheWidest() {
        assertThat(FileSize.of("ab\nabcd\nabc\nabcd\n")).isEqualTo(new FileSize(4, 2, 4));
        assertThat(FileSize.of("\n\n")).isEqualTo(new FileSize(0, 1, 2));
    }

    @Test
    void theWidthCountsCharactersNotBytes() {
        assertThat(FileSize.of("\uD83D\uDE00\u00E9").width()).isEqualTo(2);
    }

    @Test
    void aByteOrderMarkAtTheStartIsNotCounted() throws IOException {
        Path file = Files.writeString(root.resolve("a.txt"), "\uFEFFabc");

        assertThat(FileSize.read(file)).contains(new FileSize(3, 1, 1));
    }

    @Test
    void aTabGoesOnToTheNextTabStop() {
        assertThat(FileSize.of("\tx").width()).isEqualTo(5);
        assertThat(FileSize.of("ab\tx").width()).isEqualTo(5);
        assertThat(FileSize.of("abcd\tx").width()).isEqualTo(9);
    }

    @Test
    void aFileIsReadAsUtf8OrElseAsLatin1() throws IOException {
        String text = "h\u00E9llo\n";
        Path utf8 = Files.writeString(root.resolve("a.txt"), text);
        Path latin1 = Files.writeString(root.resolve("b.txt"), text, StandardCharsets.ISO_8859_1);

        assertThat(FileSize.read(utf8)).contains(new FileSize(5, 1, 1));
        assertThat(FileSize.read(latin1)).contains(new FileSize(5, 1, 1));
    }

    @Test
    void aFileWithAZeroByteIsBinary() throws IOException {
        Path file = Files.write(root.resolve("a.png"), new byte[] {'P', 'N', 'G', 0, 1});

        assertThat(FileSize.read(file)).isEmpty();
    }
}
