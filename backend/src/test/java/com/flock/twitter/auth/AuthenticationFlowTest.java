package com.flock.twitter.auth;

import com.flock.twitter.support.ApiTest;
import com.flock.twitter.support.Browser;
import org.junit.jupiter.api.Test;

import java.net.HttpCookie;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/** End to end: a real server, a real HTTP client, and only the cookies a browser would keep. */
class AuthenticationFlowTest extends ApiTest {

    private static final String REGISTRATION = """
            {"email": "ada@example.com", "username": "ada", "displayName": "Ada", "password": "correct horse"}""";
    private static final String CREDENTIALS = """
            {"email": "ada@example.com", "password": "correct horse"}""";

    @Test
    void registerLogOutAndLogBackIn() throws Exception {
        Browser browser = new Browser(port);
        assertThat(browser.get("/api/auth/me").statusCode()).isEqualTo(401);

        assertThat(browser.post("/api/auth/register", REGISTRATION).statusCode()).isEqualTo(201);
        assertThat(browser.get("/api/auth/me").body()).contains("\"username\":\"ada\"");

        assertThat(browser.post("/api/auth/logout", "").statusCode()).isEqualTo(204);
        assertThat(browser.get("/api/auth/me").statusCode()).isEqualTo(401);

        assertThat(browser.post("/api/auth/login", CREDENTIALS).statusCode()).isEqualTo(200);
        assertThat(browser.get("/api/auth/me").body()).contains("\"username\":\"ada\"");
    }

    @Test
    void loggingOutKillsTheSessionItself() throws Exception {
        Browser browser = new Browser(port);
        browser.post("/api/auth/register", REGISTRATION);
        HttpCookie stolen = browser.cookie("SESSION").orElseThrow();
        browser.post("/api/auth/logout", "");

        Browser thief = new Browser(port);
        thief.addCookie(stolen);

        assertThat(thief.get("/api/auth/me").statusCode()).isEqualTo(401);
    }

    @Test
    void loggingInChangesTheSessionId() throws Exception {
        Browser browser = new Browser(port);
        browser.post("/api/auth/register", REGISTRATION);
        String before = browser.cookie("SESSION").orElseThrow().getValue();

        browser.post("/api/auth/login", CREDENTIALS);

        assertThat(browser.cookie("SESSION").orElseThrow().getValue()).isNotEqualTo(before);
    }

    @Test
    void hidesTheSessionCookieFromScripts() throws Exception {
        Browser browser = new Browser(port);
        HttpResponse<String> response = browser.post("/api/auth/register", REGISTRATION);

        assertThat(response.headers().allValues("Set-Cookie"))
                .filteredOn(cookie -> cookie.startsWith("SESSION="))
                .singleElement().asString().contains("HttpOnly", "SameSite=Lax");
    }
}
