package com.flock.twitter.user;

import com.flock.twitter.support.ApiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PUT;

class ProfileApiTest extends ApiTest {

    private User ada;
    private User grace;

    @BeforeEach
    void createUsers() {
        ada = accounts.create("ada", "Ada Lovelace");
        grace = accounts.create("grace");
    }

    @Test
    void showsAnyoneTheProfileButNotTheEmail() {
        assertThat(getAs(grace, "/api/users/ADA")).hasStatusOk()
                .bodyJson().isLenientlyEqualTo("""
                        {"username": "ada", "displayName": "Ada Lovelace", "bio": ""}""")
                .doesNotHavePath("$.email");
    }

    @Test
    void answersNotFoundForAnUnknownUsername() {
        assertThat(getAs(grace, "/api/users/nobody")).hasStatus(404)
                .bodyJson().extractingPath("$.detail").isEqualTo("Nobody uses that username.");
    }

    @Test
    void needsALogin() {
        assertThat(send(GET, "/api/users/ada", "")).hasStatus(401);
        assertThat(send(PUT, "/api/users/me", "{\"displayName\": \"X\"}")).hasStatus(401);
    }

    @Test
    void updatesOnlyTheSendersOwnProfile() {
        assertThat(sendAs(ada, PUT, "/api/users/me", """
                {"displayName": " Countess Ada ", "bio": "First programmer"}""")).hasStatusOk();

        assertThat(getAs(grace, "/api/users/ada")).bodyJson().isLenientlyEqualTo("""
                {"displayName": "Countess Ada", "bio": "First programmer"}""");
        assertThat(getAs(ada, "/api/users/grace")).bodyJson().isLenientlyEqualTo("""
                {"displayName": "grace", "bio": ""}""");
    }

    @Test
    void clearsTheBioWhenNoneIsSent() {
        sendAs(ada, PUT, "/api/users/me", "{\"displayName\": \"Ada\", \"bio\": \"Something\"}");
        sendAs(ada, PUT, "/api/users/me", "{\"displayName\": \"Ada\"}");

        assertThat(getAs(ada, "/api/users/ada")).bodyJson().extractingPath("$.bio").isEqualTo("");
    }

    @Test
    void rejectsABlankNameAndALongBio() {
        assertThat(sendAs(ada, PUT, "/api/users/me", """
                {"displayName": " ", "bio": "%s"}""".formatted("a".repeat(161)))).hasStatus(400)
                .bodyJson().extractingPath("$.errors").asMap().containsOnlyKeys("displayName", "bio");
    }
}
