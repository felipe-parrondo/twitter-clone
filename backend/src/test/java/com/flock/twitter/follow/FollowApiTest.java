package com.flock.twitter.follow;

import com.flock.twitter.support.ApiTest;
import com.flock.twitter.user.User;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.PUT;

class FollowApiTest extends ApiTest {

    private User ada;
    private User grace;

    @BeforeEach
    void createUsers() {
        ada = accounts.create("ada", "Ada Lovelace");
        grace = accounts.create("grace");
    }

    @Test
    void followingIsOneWay() {
        assertThat(follow(ada, "Grace")).hasStatus(204);

        assertThat(getAs(ada, "/api/users/grace")).bodyJson().isLenientlyEqualTo("""
                {"followerCount": 1, "followingCount": 0, "followedByMe": true}""");
        assertThat(getAs(grace, "/api/users/ada")).bodyJson().isLenientlyEqualTo("""
                {"followerCount": 0, "followingCount": 1, "followedByMe": false}""");
    }

    @Test
    void followingTwiceCountsOnce() {
        follow(ada, "grace");

        assertThat(follow(ada, "grace")).hasStatus(204);
        assertThat(getAs(ada, "/api/users/grace")).bodyJson().extractingPath("$.followerCount").isEqualTo(1);
    }

    @Test
    void unfollowingCanAlsoBeRepeated() {
        follow(ada, "grace");

        assertThat(unfollow(ada, "grace")).hasStatus(204);
        assertThat(unfollow(ada, "grace")).hasStatus(204);
        assertThat(getAs(ada, "/api/users/grace")).bodyJson().isLenientlyEqualTo("""
                {"followerCount": 0, "followedByMe": false}""");
    }

    @Test
    void nobodyCanFollowThemselves() {
        assertThat(follow(ada, "ada")).hasStatus(400)
                .bodyJson().extractingPath("$.detail").isEqualTo("You can't follow yourself.");
    }

    @Test
    void answersNotFoundForAnUnknownUsername() {
        assertThat(follow(ada, "nobody")).hasStatus(404);
        assertThat(unfollow(ada, "nobody")).hasStatus(404);
        assertThat(getAs(ada, "/api/users/nobody/followers")).hasStatus(404);
        assertThat(getAs(ada, "/api/users/nobody/following")).hasStatus(404);
    }

    @Test
    void needsALogin() {
        assertThat(send(PUT, "/api/users/ada/follow", "")).hasStatus(401);
    }

    @Test
    void listsShowWhomTheViewerFollows() {
        User alan = accounts.create("alan");
        follow(ada, "grace");
        follow(alan, "grace");
        follow(grace, "ada");

        assertThat(getAs(grace, "/api/users/grace/followers")).bodyJson().isStrictlyEqualTo("""
                {"items": [
                    {"username": "alan", "displayName": "alan", "bio": "", "followedByMe": false},
                    {"username": "ada", "displayName": "Ada Lovelace", "bio": "", "followedByMe": true}
                ], "nextCursor": null}""");
        assertThat(getAs(alan, "/api/users/ada/following")).bodyJson().isLenientlyEqualTo("""
                {"items": [{"username": "grace", "followedByMe": true}]}""");
    }

    @ParameterizedTest
    @ValueSource(strings = {"followers", "following"})
    void pagesThroughLongLists(String list) throws Exception {
        IntStream.range(0, 25).mapToObj(i -> accounts.create("user_" + i)).forEach(user -> {
            follow(user, "ada");
            follow(ada, user.getUsername());
        });

        String first = getAs(ada, "/api/users/ada/" + list).getResponse().getContentAsString();
        String second = getAs(ada, "/api/users/ada/" + list + "?cursor=" + JsonPath.read(first, "$.nextCursor"))
                .getResponse().getContentAsString();

        List<String> usernames = JsonPath.read(first, "$.items[*].username");
        assertThat(usernames).hasSize(20).startsWith("user_24");
        assertThat(JsonPath.<List<String>>read(second, "$.items[*].username"))
                .containsExactly("user_4", "user_3", "user_2", "user_1", "user_0");
        assertThat(JsonPath.<String>read(second, "$.nextCursor")).isNull();
    }

    private MvcTestResult follow(User follower, String username) {
        return sendAs(follower, PUT, "/api/users/" + username + "/follow", "");
    }

    private MvcTestResult unfollow(User follower, String username) {
        return sendAs(follower, DELETE, "/api/users/" + username + "/follow", "");
    }
}
