package com.flock.twitter.common;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;

class CursorPageTest {

    @Test
    void isTheLastPageWhenNoExtraRowArrives() {
        CursorPage<Long> page = page(CursorPage.SIZE);

        assertThat(page.items()).hasSize(CursorPage.SIZE);
        assertThat(page.nextCursor()).isNull();
    }

    @Test
    void dropsTheExtraRowAndPointsAtTheLastOneShown() {
        CursorPage<Long> page = page(CursorPage.SIZE + 1);

        assertThat(page.items()).hasSize(CursorPage.SIZE).last().isEqualTo(20L);
        assertThat(Cursor.valueOf(page.nextCursor()).id()).isEqualTo(20L);
    }

    @Test
    void keepsTheCursorWhenMappingItems() {
        CursorPage<Long> page = page(CursorPage.SIZE + 1);

        assertThat(page.map(String::valueOf).items()).startsWith("1", "2");
        assertThat(page.map(String::valueOf).nextCursor()).isEqualTo(page.nextCursor());
    }

    private static CursorPage<Long> page(int rows) {
        List<Long> ids = LongStream.rangeClosed(1, rows).boxed().toList();
        return CursorPage.of(ids, id -> new Cursor(Instant.EPOCH, id));
    }
}
