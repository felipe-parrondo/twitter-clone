package com.flock.twitter.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class CursorTest {

    @Test
    void survivesARoundTripToTheMicrosecond() {
        var cursor = new Cursor(Instant.parse("2026-12-22T10:15:30.123456Z"), 42);

        assertThat(Cursor.valueOf(cursor.encode())).isEqualTo(cursor);
    }

    @Test
    void startsAtTheBeginningWhenBlank() {
        assertThat(Cursor.valueOf("")).isEqualTo(Cursor.START);
    }

    @ParameterizedTest
    @ValueSource(strings = {"no separator", "x:1", "1:x", "1:", "-1:5", "9223372036854775807:5"})
    void rejectsAnythingItDidNotIssue(String position) {
        String encoded = Base64.getUrlEncoder().encodeToString(position.getBytes(StandardCharsets.US_ASCII));

        assertThatIllegalArgumentException().isThrownBy(() -> Cursor.valueOf(encoded));
        assertThatIllegalArgumentException().isThrownBy(() -> Cursor.valueOf("!not base64!"));
    }
}
