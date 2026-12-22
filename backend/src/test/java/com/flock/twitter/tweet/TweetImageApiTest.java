package com.flock.twitter.tweet;

import com.flock.twitter.support.Accounts;
import com.flock.twitter.support.ApiTest;
import com.flock.twitter.support.Browser;
import com.flock.twitter.support.TestImages;
import com.flock.twitter.user.User;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;

class TweetImageApiTest extends ApiTest {

    private User ada;
    private User grace;

    @BeforeEach
    void createUsers() {
        ada = accounts.create("ada");
        grace = accounts.create("grace");
    }

    @Test
    void attachesAnImageThatOthersCanSee() throws Exception {
        MvcTestResult created = tweetAs(ada, "My notes", null, TestImages.blue("png", 30, 20));
        assertThat(created).hasStatus(201);
        int id = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        assertThat(getAs(grace, "/api/users/ada/tweets")).bodyJson().isLenientlyEqualTo("""
                {"items": [{"content": "My notes",
                            "image": {"url": "/api/tweets/%d/image", "width": 30, "height": 20}}]}""".formatted(id));

        MvcTestResult image = getAs(grace, "/api/tweets/{id}/image", id);
        assertThat(image).hasStatusOk().hasContentType("image/jpeg")
                .hasHeader("Cache-Control", "max-age=31536000, private, immutable");
        assertThat(TestImages.decode(image.getResponse().getContentAsByteArray()).getWidth()).isEqualTo(30);
    }

    @Test
    void needsNoTextBesideAnImage() {
        assertThat(tweetAs(ada, "", null, TestImages.blue("jpeg", 8, 8))).hasStatus(201);
    }

    @Test
    void explainsWhatIsWrongWithAFile() {
        assertThat(tweetAs(ada, "Look", null, "not an image".getBytes(StandardCharsets.UTF_8))).hasStatus(400)
                .bodyJson().extractingPath("$.errors.image").isEqualTo("Choose a JPEG or PNG image");
        assertThat(jdbc.queryForObject("select count(*) from tweets", Integer.class)).isZero();
    }

    /** Over real HTTP, because the server itself enforces this limit. */
    @Test
    void explainsThatAFileIsTooLarge() throws Exception {
        Browser browser = new Browser(port);
        browser.logIn("ada@example.com", Accounts.PASSWORD);
        String form = """
                --edge\r
                Content-Disposition: form-data; name="image"; filename="large.jpg"\r
                \r
                %s\r
                --edge--\r
                """.formatted("x".repeat(5 * 1024 * 1024 + 1));

        HttpResponse<String> response = browser.post(
                "/api/tweets", "multipart/form-data; boundary=edge", form.getBytes(StandardCharsets.US_ASCII));

        assertThat(response.statusCode()).isEqualTo(413);
        assertThat(JsonPath.<String>read(response.body(), "$.errors.image"))
                .isEqualTo("Choose an image of 5 MB or less");
    }

    @Test
    void deletesTheImageWithItsTweet() {
        tweetAs(ada, "Oops", null, TestImages.blue("jpeg", 8, 8));
        long id = jdbc.queryForObject("select id from tweets", Long.class);

        assertThat(sendAs(ada, DELETE, "/api/tweets/" + id, "")).hasStatus(204);

        assertThat(getAs(ada, "/api/tweets/{id}/image", id)).hasStatus(404);
        assertThat(jdbc.queryForObject("select count(*) from tweet_images", Integer.class)).isZero();
    }

    @Test
    void needsALogin() {
        tweetAs(ada, "Private", null, TestImages.blue("jpeg", 8, 8));
        long id = jdbc.queryForObject("select id from tweets", Long.class);

        assertThat(send(GET, "/api/tweets/" + id + "/image", "")).hasStatus(401);
    }
}
