package com.flock.twitter.common;

import org.springframework.data.domain.Limit;

import java.util.List;
import java.util.function.Function;

/** One page of a list. {@code nextCursor} is null on the last page. */
public record CursorPage<T>(List<T> items, String nextCursor) {

    public static final int SIZE = 20;

    /** Queries ask for one row more than a page holds. If it arrives, there is a next page. */
    public static final Limit FETCH_LIMIT = Limit.of(SIZE + 1);

    public static <T> CursorPage<T> of(List<T> rows, Function<T, Cursor> position) {
        if (rows.size() <= SIZE) {
            return new CursorPage<>(rows, null);
        }
        List<T> items = rows.subList(0, SIZE);
        return new CursorPage<>(items, position.apply(items.getLast()).encode());
    }

    public <R> CursorPage<R> map(Function<T, R> mapper) {
        return new CursorPage<>(items.stream().map(mapper).toList(), nextCursor);
    }
}
