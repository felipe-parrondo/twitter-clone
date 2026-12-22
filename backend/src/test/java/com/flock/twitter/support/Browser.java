package com.flock.twitter.support;

import java.io.IOException;
import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandler;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Talks to the running server over HTTP. Keeps cookies and echoes the CSRF cookie, as the web app does. */
public class Browser {

    private final CookieManager cookies = new CookieManager();
    private final HttpClient http = HttpClient.newBuilder().cookieHandler(cookies).build();
    private final int port;

    public Browser(int port) {
        this.port = port;
    }

    public HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return get(path, BodyHandlers.ofString());
    }

    public <T> HttpResponse<T> get(String path, BodyHandler<T> handler) throws IOException, InterruptedException {
        return http.send(HttpRequest.newBuilder(uri(path)).build(), handler);
    }

    public HttpResponse<String> post(String path, String json) throws IOException, InterruptedException {
        return post(path, "application/json", json.getBytes());
    }

    public HttpResponse<String> post(String path, String contentType, byte[] body)
            throws IOException, InterruptedException {
        if (cookie("XSRF-TOKEN").isEmpty()) {
            assertThat(get("/api/auth/csrf").statusCode()).isEqualTo(204);
        }
        return http.send(HttpRequest.newBuilder(uri(path))
                .header("Content-Type", contentType)
                .header("X-XSRF-TOKEN", cookie("XSRF-TOKEN").orElseThrow().getValue())
                .POST(BodyPublishers.ofByteArray(body)).build(), BodyHandlers.ofString());
    }

    public void logIn(String email, String password) throws IOException, InterruptedException {
        assertThat(post("/api/auth/login", """
                {"email": "%s", "password": "%s"}""".formatted(email, password)).statusCode()).isEqualTo(200);
    }

    /** Starts listening for live updates, as the web app does while it is on screen. */
    public EventStream events() throws IOException, InterruptedException {
        HttpResponse<Stream<String>> response = get("/api/events", BodyHandlers.ofLines());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("text/event-stream");
        return new EventStream(response.body());
    }

    public Optional<HttpCookie> cookie(String name) {
        return cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals(name)).findFirst();
    }

    public void addCookie(HttpCookie cookie) {
        cookies.getCookieStore().add(uri("/"), cookie);
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }
}
