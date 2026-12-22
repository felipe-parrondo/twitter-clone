package com.flock.twitter.common;

import java.util.Locale;

/** Normalises text that people type, before it is validated or stored. */
public final class Text {

    private Text() {
    }

    /** Trims the value and removes NUL characters, which PostgreSQL cannot store. Null stays null. */
    public static String clean(String value) {
        return value == null ? null : value.replace("\0", "").strip();
    }

    /** {@link #clean(String)}, in lower case. For identifiers that ignore case. */
    public static String cleanLowerCase(String value) {
        return value == null ? null : clean(value).toLowerCase(Locale.ROOT);
    }
}
