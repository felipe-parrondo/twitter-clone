package com.flock.twitter.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextTest {

    @Test
    void trimsAndRemovesNulCharacters() {
        assertThat(Text.clean("  hello\0 world \n")).isEqualTo("hello world");
    }

    @Test
    void keepsLineBreaksInsideTheText() {
        assertThat(Text.clean("one\n\ntwo")).isEqualTo("one\n\ntwo");
    }

    @Test
    void lowerCasesTheSameWayInEveryLocale() {
        assertThat(Text.cleanLowerCase(" INFO@Example.COM ")).isEqualTo("info@example.com");
    }

    @Test
    void leavesNullForTheValidatorToReport() {
        assertThat(Text.clean(null)).isNull();
        assertThat(Text.cleanLowerCase(null)).isNull();
    }
}
