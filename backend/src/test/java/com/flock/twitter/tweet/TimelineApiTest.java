package com.flock.twitter.tweet;

import com.flock.twitter.support.ApiTest;
import com.flock.twitter.support.Tweets;
import com.flock.twitter.user.User;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.UnsupportedEncodingException;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PUT;

class TimelineApiTest extends ApiTest {

    private User ada;
    private User grace;
    private User stranger;

    @BeforeEach
    void createUsers() {
        ada = accounts.create("ada");
        grace = accounts.create("grace");
        stranger = accounts.create("stranger");
        sendAs(ada, PUT, "/api/users/grace/follow", "");
    }

    @Test
    void mixesFollowedUsersWithTheViewersOwnTweetsNewestFirst() throws Exception {
        tweets.create(grace, "first", Tweets.NOON);
        tweets.create(ada, "second", Tweets.NOON.plusSeconds(1));
        tweets.create(grace, "third", Tweets.NOON.plusSeconds(2));
        tweets.create(stranger, "not followed", Tweets.NOON.plusSeconds(3));

        assertThat(contents(timeline(ada, ""))).containsExactly("third", "second", "first");
        assertThat(contents(timeline(grace, ""))).as("following is one way").containsExactly("third", "first");
    }

    @Test
    void dropsTweetsFromSomeoneAsSoonAsTheyAreUnfollowed() throws Exception {
        tweets.create(grace, "hello");

        sendAs(ada, DELETE, "/api/users/grace/follow", "");

        assertThat(contents(timeline(ada, ""))).isEmpty();
    }

    @Test
    void pagesAcrossAuthorsWithoutGapsOrRepeats() throws Exception {
        IntStream.range(0, 30).forEach(i ->
                tweets.create(i % 2 == 0 ? ada : grace, "tweet " + i, Tweets.NOON.plusSeconds(i / 3)));

        String first = timeline(ada, "");
        String second = timeline(ada, JsonPath.read(first, "$.nextCursor"));

        assertThat(contents(first)).hasSize(20).startsWith("tweet 29", "tweet 28", "tweet 27");
        assertThat(contents(second)).hasSize(10).endsWith("tweet 1", "tweet 0")
                .doesNotContainAnyElementsOf(contents(first));
        assertThat(JsonPath.<String>read(second, "$.nextCursor")).isNull();
    }

    @Test
    void needsALogin() {
        assertThat(send(GET, "/api/timeline", "")).hasStatus(401);
    }

    private String timeline(User viewer, String cursor) throws UnsupportedEncodingException {
        return getAs(viewer, "/api/timeline?cursor=" + cursor).getResponse().getContentAsString();
    }

    private static List<String> contents(String page) {
        return JsonPath.read(page, "$.items[*].content");
    }
}
