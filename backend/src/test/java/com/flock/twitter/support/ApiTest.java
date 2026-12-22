package com.flock.twitter.support;

import com.flock.twitter.auth.AuthenticatedUser;
import com.flock.twitter.user.User;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

/**
 * Runs the whole application against a real PostgreSQL, starting each test with empty tables.
 * Every integration test extends this, so they share one application context and one container.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, Accounts.class, Tweets.class})
public abstract class ApiTest {

    /**
     * Requests repeat this cookie in a header, as the web app does. Spring's own csrf() helper would replace
     * the cookie handling of the shared application, for every test that runs after it.
     */
    private static final Cookie CSRF_COOKIE = new Cookie("XSRF-TOKEN", "test-token");

    @Autowired
    protected MockMvcTester mvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected Accounts accounts;

    @Autowired
    protected Tweets tweets;

    /** For tests that use a {@link Browser} rather than {@link #mvc}. */
    @LocalServerPort
    protected int port;

    @BeforeEach
    void emptyTables() {
        jdbc.execute("truncate table users, spring_session cascade");
    }

    /** Sends a request without logging in. */
    protected MvcTestResult send(HttpMethod method, String path, String json) {
        return request(method, path, json).exchange();
    }

    /** Sends a request as the given user, skipping the login itself. */
    protected MvcTestResult sendAs(User sender, HttpMethod method, String path, String json) {
        return request(method, path, json).with(user(new AuthenticatedUser(sender))).exchange();
    }

    protected MvcTestResult tweetAs(User author, String content) {
        return tweetAs(author, content, null, null);
    }

    /** Posts the form that the web app sends. The tweet to reply to and the image may be null. */
    protected MvcTestResult tweetAs(User author, String content, Long replyToId, byte[] image) {
        var form = mvc.post().uri("/api/tweets").multipart()
                .cookie(CSRF_COOKIE).header("X-XSRF-TOKEN", CSRF_COOKIE.getValue())
                .with(user(new AuthenticatedUser(author)))
                .param("content", content);
        if (replyToId != null) {
            form.param("replyToId", replyToId.toString());
        }
        if (image != null) {
            form.file(new MockMultipartFile("image", image));
        }
        return form.exchange();
    }

    protected MvcTestResult getAs(User sender, String path, Object... uriVariables) {
        return mvc.get().uri(path, uriVariables).with(user(new AuthenticatedUser(sender))).exchange();
    }

    private MockMvcTester.MockMvcRequestBuilder request(HttpMethod method, String path, String json) {
        return mvc.method(method).uri(path)
                .cookie(CSRF_COOKIE).header("X-XSRF-TOKEN", CSRF_COOKIE.getValue())
                .contentType(MediaType.APPLICATION_JSON).content(json);
    }
}
