package com.flock.twitter.common;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

/**
 * A position in a list sorted newest first: the last row the client has seen. The id separates rows
 * created at the same instant. Clients receive it as an opaque string.
 */
public record Cursor(Instant createdAt, long id) {

    /** Sorts before every real row, so the first page needs no query of its own. */
    public static final Cursor START = new Cursor(Instant.parse("9999-12-31T00:00:00Z"), Long.MAX_VALUE);

    /** Spring calls this to convert the request parameter. A blank value means the first page. */
    public static Cursor valueOf(String encoded) {
        if (encoded.isBlank()) {
            return START;
        }
        String[] parts = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.US_ASCII).split(":", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Not a cursor");
        }
        Instant createdAt = Instant.EPOCH.plus(Long.parseLong(parts[0]), ChronoUnit.MICROS);
        if (createdAt.isBefore(Instant.EPOCH) || createdAt.isAfter(START.createdAt)) {
            throw new IllegalArgumentException("Cursor out of range");
        }
        return new Cursor(createdAt, Long.parseLong(parts[1]));
    }

    public String encode() {
        String position = ChronoUnit.MICROS.between(Instant.EPOCH, createdAt) + ":" + id;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(position.getBytes(StandardCharsets.US_ASCII));
    }
}
