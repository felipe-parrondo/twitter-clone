package com.flock.twitter.auth;

import com.flock.twitter.support.Accounts;
import com.flock.twitter.support.ApiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;

class LoginApiTest extends ApiTest {

    @BeforeEach
    void createAda() {
        accounts.create("ada", "Ada Lovelace");
    }

    @Test
    void returnsTheAccount() {
        assertThat(login(" ADA@example.com ", Accounts.PASSWORD)).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {"email": "ada@example.com", "username": "ada", "displayName": "Ada Lovelace"}""");
    }

    @Test
    void givesTheSameAnswerForAWrongPasswordAndAnUnknownEmail() throws Exception {
        MvcTestResult wrongPassword = login("ada@example.com", "wrong horse");
        MvcTestResult unknownEmail = login("nobody@example.com", Accounts.PASSWORD);

        assertThat(wrongPassword).hasStatus(401);
        assertThat(unknownEmail).hasStatus(401);
        assertThat(unknownEmail.getResponse().getContentAsString())
                .isEqualTo(wrongPassword.getResponse().getContentAsString())
                .contains("Wrong email or password.");
    }

    @Test
    void rejectsAPasswordTooLongForBcryptLikeAnyOtherWrongPassword() {
        assertThat(login("ada@example.com", "x".repeat(500))).hasStatus(401);
    }

    @Test
    void asksForMissingFields() {
        assertThat(send(HttpMethod.POST, "/api/auth/login", "{}")).hasStatus(400)
                .bodyJson().extractingPath("$.errors").asMap().containsOnlyKeys("email", "password");
    }

    @Test
    void neverStoresThePasswordHashInTheSession() {
        login("ada@example.com", Accounts.PASSWORD);

        byte[] session = jdbc.queryForObject(
                "select attribute_bytes from spring_session_attributes where attribute_name = 'SPRING_SECURITY_CONTEXT'",
                byte[].class);
        assertThat(new String(session)).contains("ada").doesNotContain("bcrypt");
    }

    @ParameterizedTest
    @CsvSource({"GET, /api/auth/me", "POST, /api/auth/unknown", "GET, /api/unknown", "GET, /actuator/env"})
    void protectsEverythingElse(String method, String path) {
        assertThat(send(HttpMethod.valueOf(method), path, "")).hasStatus(401)
                .bodyJson().extractingPath("$.detail").isEqualTo("Log in to continue.");
    }

    private MvcTestResult login(String email, String password) {
        return send(HttpMethod.POST, "/api/auth/login", """
                {"email": "%s", "password": "%s"}""".formatted(email, password));
    }
}
