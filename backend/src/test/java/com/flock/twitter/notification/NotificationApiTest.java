package com.flock.twitter.notification;

import com.flock.twitter.support.ApiTest;
import com.flock.twitter.user.User;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;

class NotificationApiTest extends ApiTest {

    private User ada;
    private User grace;
    private long tweet;

    @BeforeEach
    void createATweet() {
        ada = accounts.create("ada", "Ada Lovelace");
        grace = accounts.create("grace");
        tweet = tweets.create(grace, "COBOL is fine");
    }

    @Test
    void tellsPeopleAboutFollowersAndLikesNewestFirst() {
        follow(ada, PUT);
        like(ada, PUT);

        assertThat(getAs(grace, "/api/notifications")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                {"items": [
                    {"type": "LIKE", "read": false, "tweetContent": "COBOL is fine",
                     "actor": {"username": "ada", "displayName": "Ada Lovelace"}},
                    {"type": "FOLLOW", "read": false, "tweetContent": null, "actor": {"username": "ada"}}
                ], "nextCursor": null}""");
        assertThat(unread(grace)).isEqualTo(2);
        assertThat(unread(ada)).as("the person who acted").isZero();
    }

    @Test
    void tellsPeopleAboutRepliesAndPointsToTheReply() {
        reply(ada, "Is it, though?");

        long replyId = jdbc.queryForObject("select max(id) from tweets", Long.class);
        assertThat(getAs(grace, "/api/notifications")).bodyJson().isLenientlyEqualTo("""
                {"items": [{"type": "REPLY", "tweetId": %d, "tweetContent": "Is it, though?",
                            "actor": {"username": "ada"}}]}""".formatted(replyId));

        sendAs(ada, DELETE, "/api/tweets/" + replyId, "");
        assertThat(types(grace)).as("after the reply was deleted").isEmpty();
    }

    @Test
    void ignoresWhatPeopleDoToTheirOwnTweets() {
        like(grace, PUT);
        reply(grace, "I mean it");

        assertThat(unread(grace)).isZero();
    }

    @Test
    void takesNotificationsBackWhenTheActionIsUndone() {
        follow(ada, PUT);
        like(ada, PUT);

        follow(ada, DELETE);
        assertThat(types(grace)).containsExactly("LIKE");

        like(ada, DELETE);
        assertThat(types(grace)).isEmpty();
    }

    @Test
    void cannotBeUsedToSpamByRepeatingOrToggling() {
        IntStream.range(0, 3).forEach(i -> {
            like(ada, PUT);
            like(ada, DELETE);
            like(ada, PUT);
            like(ada, PUT);
        });

        assertThat(types(grace)).containsExactly("LIKE");
    }

    @Test
    void disappearWithTheTweetTheyAreAbout() {
        like(ada, PUT);

        sendAs(grace, DELETE, "/api/tweets/" + tweet, "");

        assertThat(types(grace)).isEmpty();
    }

    @Test
    void marksReadOnlyWhatWasSeenAndOnlyYourOwn() {
        follow(ada, PUT);
        follow(grace, "ada", PUT);
        long newestSeen = jdbc.queryForObject(
                "select max(id) from notifications where recipient_id = ?", Long.class, grace.getId());
        like(ada, PUT); // arrives after the list was loaded

        assertThat(sendAs(grace, POST, "/api/notifications/read", "{\"newestSeenId\": %d}".formatted(newestSeen)))
                .hasStatus(204);

        assertThat(unread(grace)).isEqualTo(1);
        assertThat(getAs(grace, "/api/notifications")).bodyJson().isLenientlyEqualTo("""
                {"items": [{"type": "LIKE", "read": false}, {"type": "FOLLOW", "read": true}]}""");
        assertThat(unread(ada)).isEqualTo(1);
    }

    @Test
    void pagesThroughOlderOnes() throws Exception {
        IntStream.range(0, 21).forEach(i -> like(accounts.create("user_" + i), PUT));

        String first = getAs(grace, "/api/notifications").getResponse().getContentAsString();
        String second = getAs(grace, "/api/notifications?cursor=" + JsonPath.read(first, "$.nextCursor"))
                .getResponse().getContentAsString();

        assertThat(JsonPath.<List<String>>read(first, "$.items[*].actor.username")).hasSize(20).startsWith("user_20");
        assertThat(JsonPath.<List<String>>read(second, "$.items[*].actor.username")).containsExactly("user_0");
    }

    @Test
    void needALogin() {
        assertThat(send(GET, "/api/notifications", "")).hasStatus(401);
        assertThat(send(GET, "/api/notifications/unread-count", "")).hasStatus(401);
        assertThat(send(POST, "/api/notifications/read", "{\"newestSeenId\": 1}")).hasStatus(401);
    }

    private void follow(User follower, HttpMethod method) {
        follow(follower, "grace", method);
    }

    private void follow(User follower, String username, HttpMethod method) {
        assertThat(sendAs(follower, method, "/api/users/" + username + "/follow", "")).hasStatus(204);
    }

    private void like(User user, HttpMethod method) {
        assertThat(sendAs(user, method, "/api/tweets/" + tweet + "/like", "")).hasStatus(204);
    }

    private void reply(User user, String content) {
        assertThat(sendAs(user, POST, "/api/tweets", """
                {"content": "%s", "replyToId": %d}""".formatted(content, tweet))).hasStatus(201);
    }

    private int unread(User user) {
        return read(user, "/api/notifications/unread-count", "$.count");
    }

    private List<String> types(User user) {
        return read(user, "/api/notifications", "$.items[*].type");
    }

    private <V> V read(User user, String path, String expression) {
        try {
            return JsonPath.read(getAs(user, path).getResponse().getContentAsString(), expression);
        } catch (java.io.UnsupportedEncodingException e) {
            throw new AssertionError(e);
        }
    }
}
