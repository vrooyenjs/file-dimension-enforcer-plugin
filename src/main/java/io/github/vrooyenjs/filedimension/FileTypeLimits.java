package io.github.vrooyenjs.filedimension;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** The limits of some file types, as set in the POM. A limit not set keeps that of the goal. */
public class FileTypeLimits {

    /** The file types, split by commas, for example {@code md} or {@code ts, js}. */
    String type;

    /** How many characters wide a file may be before a warning; 0 for no limit; or null. */
    Integer x;

    /** How many lines a file may have before a warning; 0 for no limit; or null. */
    Integer y;

    /** Makes settings with no type and no limit set; Maven sets the fields. */
    public FileTypeLimits() {
        super();
    }

    /**
     * Splits the file types.
     *
     * @return each type, in lower case and with no dot before it
     * @throws IllegalArgumentException if no type is set
     */
    List<String> types() {
        List<String> types =
                Arrays.stream((type == null ? "" : type).split(","))
                        .map(name -> name.strip().toLowerCase(Locale.ROOT))
                        .map(name -> name.startsWith(".") ? name.substring(1) : name)
                        .filter(name -> !name.isEmpty())
                        .toList();
        if (types.isEmpty()) {
            throw new IllegalArgumentException("Each <fileType> needs a <type>, such as md.");
        }
        return types;
    }
}
