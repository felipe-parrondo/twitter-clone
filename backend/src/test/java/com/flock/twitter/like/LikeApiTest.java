package com.flock.twitter.like;

import com.flock.twitter.support.ApiTest;
import com.flock.twitter.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.json.AbstractJsonContentAssert;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.PUT;

class LikeApiTest extends ApiTest {

    private User ada;
    private User grace;
    private long tweet;

    @BeforeEach
    void createATweet() {
        ada = accounts.create("ada");
        grace = accounts.create("grace");
        tweet = tweets.create(grace, "like me");
    }

    @Test
    void countsEveryonesLikesButMarksOnlyYourOwn() {
        assertThat(like(grace, tweet)).as("your own tweets can be liked").hasStatus(204);
        assertThatTweet(ada).isLenientlyEqualTo(likes(1, false));

        assertThat(like(ada, tweet)).hasStatus(204);
        assertThatTweet(ada).isLenientlyEqualTo(likes(2, true));
    }

    @Test
    void showsLikesOnTheTimelineToo() {
        like(ada, tweet);

        assertThat(getAs(grace, "/api/timeline")).bodyJson().isLenientlyEqualTo(likes(1, false));
    }

    @Test
    void likingTwiceCountsOnce() {
        like(ada, tweet);

        assertThat(like(ada, tweet)).hasStatus(204);
        assertThatTweet(ada).isLenientlyEqualTo(likes(1, true));
    }

    @Test
    void unlikingRemovesOnlyYourOwnLikeAndCanBeRepeated() {
        like(ada, tweet);
        like(grace, tweet);

        assertThat(unlike(ada, tweet)).hasStatus(204);
        assertThat(unlike(ada, tweet)).hasStatus(204);
        assertThatTweet(ada).isLenientlyEqualTo(likes(1, false));
    }

    @Test
    void answersNotFoundForAMissingTweet() {
        assertThat(like(ada, -1)).hasStatus(404);
        assertThat(unlike(ada, -1)).hasStatus(404);
    }

    @Test
    void deletingATweetDeletesItsLikes() {
        like(ada, tweet);

        assertThat(sendAs(grace, DELETE, "/api/tweets/" + tweet, "")).hasStatus(204);
        assertThat(jdbc.queryForObject("select count(*) from likes", Integer.class)).isZero();
    }

    @Test
    void needsALogin() {
        assertThat(send(PUT, "/api/tweets/" + tweet + "/like", "")).hasStatus(401);
    }

    private MvcTestResult like(User user, long tweetId) {
        return sendAs(user, PUT, "/api/tweets/" + tweetId + "/like", "");
    }

    private MvcTestResult unlike(User user, long tweetId) {
        return sendAs(user, DELETE, "/api/tweets/" + tweetId + "/like", "");
    }

    private AbstractJsonContentAssert<?> assertThatTweet(User viewer) {
        return assertThat(getAs(viewer, "/api/users/grace/tweets")).bodyJson();
    }

    private static String likes(int count, boolean mine) {
        return "{\"items\": [{\"likeCount\": %d, \"likedByMe\": %b}]}".formatted(count, mine);
    }
}
