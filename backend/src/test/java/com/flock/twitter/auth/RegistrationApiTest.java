package com.flock.twitter.auth;

import com.flock.twitter.support.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;

class RegistrationApiTest extends ApiTest {

    private static final String ADA = """
            {"email": "Ada@Example.com", "username": "Ada", "displayName": "Ada Lovelace", "password": "correct horse"}""";

    @Test
    void createsAnAccountAndHashesThePassword() {
        assertThat(post("/api/auth/register", ADA)).hasStatus(201).bodyJson().isLenientlyEqualTo("""
                {"email": "ada@example.com", "username": "ada", "displayName": "Ada Lovelace", "bio": ""}""");

        assertThat(jdbc.queryForObject("select password_hash from users", String.class))
                .startsWith("{bcrypt}").doesNotContain("correct horse");
    }

    @Test
    void neverReturnsThePasswordOrItsHash() {
        assertThat(post("/api/auth/register", ADA)).bodyText().doesNotContainIgnoringCase("password", "bcrypt");
    }

    @Test
    void reportsEveryInvalidField() {
        assertThat(post("/api/auth/register", "{}")).hasStatus(400)
                .bodyJson().extractingPath("$.errors").asMap()
                .containsOnlyKeys("email", "username", "displayName", "password");
    }

    @Test
    void saysWhichFieldsAreTakenIgnoringCase() {
        post("/api/auth/register", ADA);

        assertThat(post("/api/auth/register", ADA.replace("Ada@", "ADA@"))).hasStatus(409)
                .bodyJson().extractingPath("$.errors").asMap().containsOnlyKeys("email", "username");
    }

    @Test
    void rejectsMalformedJson() {
        assertThat(post("/api/auth/register", "{")).hasStatus(400);
    }

    @Test
    void rejectsRequestsWithoutACsrfToken() {
        assertThat(mvc.post().uri("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(ADA))
                .hasStatus(403);
        assertThat(jdbc.queryForObject("select count(*) from users", Integer.class)).isZero();
    }
}
