package com.flock.twitter.tweet;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;

class CreateTweetRequestTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\n\t", "\0"})
    void needsTextUnlessThereIsAnImage(String content) {
        MockMultipartFile image = new MockMultipartFile("image", new byte[]{1});
        MockMultipartFile noFileChosen = new MockMultipartFile("image", new byte[0]);

        assertThat(isValid(content)).isFalse();
        assertThat(VALIDATOR.validate(new CreateTweetRequest(content, null, noFileChosen))).isNotEmpty();
        assertThat(VALIDATOR.validate(new CreateTweetRequest(content, null, image))).isEmpty();
    }

    @Test
    void allowsExactly280Characters() {
        assertThat(isValid("a".repeat(280))).isTrue();
        assertThat(isValid("a".repeat(281))).isFalse();
    }

    @Test
    void countsAnEmojiAsOneCharacter() {
        assertThat(isValid("🐦".repeat(280))).isTrue();
        assertThat(isValid("🐦".repeat(281))).isFalse();
    }

    @Test
    void ignoresSurroundingSpaceWhenCounting() {
        assertThat(isValid("  " + "a".repeat(280) + "  ")).isTrue();
    }

    private static boolean isValid(String content) {
        return VALIDATOR.validate(new CreateTweetRequest(content, null, null)).isEmpty();
    }
}
