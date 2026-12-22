package com.flock.twitter.auth;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RegisterRequestTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void normalisesIdentifiersButNeverThePassword() {
        var request = new RegisterRequest(" Ada@Example.com ", " Ada_L ", " Ada Lovelace ", " spaced out ");

        assertThat(request).isEqualTo(
                new RegisterRequest("ada@example.com", "ada_l", "Ada Lovelace", " spaced out "));
        assertThat(invalidFields(request)).isEmpty();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "ada", "ada@", "@example.com", "ada@localhost"})
    void rejectsBadEmails(String email) {
        assertThat(invalidFields(new RegisterRequest(email, "ada", "Ada", "correct horse"))).contains("email");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " "})
    void givesOneMessageForABlankEmail(String email) {
        assertThat(VALIDATOR.validate(new RegisterRequest(email, "ada", "Ada", "correct horse")))
                .singleElement().extracting(ConstraintViolation::getMessage).isEqualTo("Enter your email");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "ab", "sixteen_letters_", "has space", "dash-ed", "ünicode"})
    void rejectsBadUsernames(String username) {
        assertThat(invalidFields(new RegisterRequest("ada@example.com", username, "Ada", "correct horse")))
                .containsExactly("username");
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "exactly_fifteen", "under_score", "123"})
    void acceptsGoodUsernames(String username) {
        assertThat(invalidFields(new RegisterRequest("ada@example.com", username, "Ada", "correct horse"))).isEmpty();
    }

    @Test
    void limitsPasswordsToWhatBcryptReads() {
        assertThat(invalidFields(withPassword("1234567"))).containsExactly("password");
        assertThat(invalidFields(withPassword("12345678"))).isEmpty();
        assertThat(invalidFields(withPassword("x".repeat(72)))).isEmpty();
        assertThat(invalidFields(withPassword("x".repeat(73)))).containsExactly("password");
        assertThat(invalidFields(withPassword("é".repeat(37)))).as("74 bytes").containsExactly("password");
        assertThat(invalidFields(withPassword(null))).containsExactly("password");
    }

    @Test
    void countsAnEmojiInTheNameAsOneCharacter() {
        assertThat(invalidFields(withName("🐦".repeat(50)))).isEmpty();
        assertThat(invalidFields(withName("🐦".repeat(51)))).containsExactly("displayName");
        assertThat(invalidFields(withName("   "))).containsExactly("displayName");
    }

    private static RegisterRequest withPassword(String password) {
        return new RegisterRequest("ada@example.com", "ada", "Ada", password);
    }

    private static RegisterRequest withName(String name) {
        return new RegisterRequest("ada@example.com", "ada", name, "correct horse");
    }

    private static List<String> invalidFields(RegisterRequest request) {
        return VALIDATOR.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath).map(Object::toString).distinct().toList();
    }
}
