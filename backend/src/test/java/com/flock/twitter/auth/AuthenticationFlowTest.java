package com.flock.twitter.auth;

import com.flock.twitter.support.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.IOException;
import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** End to end: a real server, a real HTTP client, and only the cookies a browser would keep. */
class AuthenticationFlowTest extends ApiTest {

    private static final String REGISTRATION = """
            {"email": "ada@example.com", "username": "ada", "displayName": "Ada", "password": "correct horse"}""";
    private static final String CREDENTIALS = """
            {"email": "ada@example.com", "password": "correct horse"}""";

    @LocalServerPort
    private int port;

    @Test
    void registerLogOutAndLogBackIn() throws Exception {
        Browser browser = new Browser();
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
        Browser browser = new Browser();
        browser.post("/api/auth/register", REGISTRATION);
        HttpCookie stolen = browser.cookie("SESSION").orElseThrow();
        browser.post("/api/auth/logout", "");

        Browser thief = new Browser();
        thief.cookies.getCookieStore().add(uri("/"), stolen);

        assertThat(thief.get("/api/auth/me").statusCode()).isEqualTo(401);
    }

    @Test
    void loggingInChangesTheSessionId() throws Exception {
        Browser browser = new Browser();
        browser.post("/api/auth/register", REGISTRATION);
        String before = browser.cookie("SESSION").orElseThrow().getValue();

        browser.post("/api/auth/login", CREDENTIALS);

        assertThat(browser.cookie("SESSION").orElseThrow().getValue()).isNotEqualTo(before);
    }

    @Test
    void hidesTheSessionCookieFromScripts() throws Exception {
        Browser browser = new Browser();
        HttpResponse<String> response = browser.post("/api/auth/register", REGISTRATION);

        assertThat(response.headers().allValues("Set-Cookie"))
                .filteredOn(cookie -> cookie.startsWith("SESSION="))
                .singleElement().asString().contains("HttpOnly", "SameSite=Lax");
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    /** Keeps cookies and echoes the CSRF cookie in a header, as the web app does. */
    private class Browser {

        private final CookieManager cookies = new CookieManager();
        private final HttpClient http = HttpClient.newBuilder().cookieHandler(cookies).build();

        HttpResponse<String> get(String path) throws IOException, InterruptedException {
            return http.send(HttpRequest.newBuilder(uri(path)).build(), BodyHandlers.ofString());
        }

        HttpResponse<String> post(String path, String json) throws IOException, InterruptedException {
            if (cookie("XSRF-TOKEN").isEmpty()) {
                assertThat(get("/api/auth/csrf").statusCode()).isEqualTo(204);
            }
            return http.send(HttpRequest.newBuilder(uri(path))
                    .header("Content-Type", "application/json")
                    .header("X-XSRF-TOKEN", cookie("XSRF-TOKEN").orElseThrow().getValue())
                    .POST(BodyPublishers.ofString(json)).build(), BodyHandlers.ofString());
        }

        Optional<HttpCookie> cookie(String name) {
            return cookies.getCookieStore().getCookies().stream()
                    .filter(cookie -> cookie.getName().equals(name)).findFirst();
        }
    }
}
