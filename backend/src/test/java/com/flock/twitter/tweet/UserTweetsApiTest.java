package com.flock.twitter.tweet;

import com.flock.twitter.support.ApiTest;
import com.flock.twitter.support.Tweets;
import com.flock.twitter.user.User;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class UserTweetsApiTest extends ApiTest {

    private User ada;
    private User grace;

    @BeforeEach
    void createUsers() {
        ada = accounts.create("ada");
        grace = accounts.create("grace");
    }

    @Test
    void listsOnlyThatUsersTweetsNewestFirst() {
        tweets.create(ada, "older", Tweets.NOON);
        tweets.create(ada, "newer", Tweets.NOON.plusSeconds(1));
        tweets.create(grace, "someone else's", Tweets.NOON);

        assertThat(getAs(grace, "/api/users/Ada/tweets")).hasStatusOk().bodyJson()
                .hasPathSatisfying("$.items[*].content", content ->
                        assertThat(content).asArray().containsExactly("newer", "older"))
                .extractingPath("$.nextCursor").isNull();
    }

    @Test
    void pagesThroughTweetsWrittenAtTheSameInstantWithoutLosingOrRepeatingAny() throws Exception {
        List<Integer> expected = IntStream.range(0, 45)
                .mapToObj(i -> (int) tweets.create(ada, "tweet " + i)).toList().reversed();

        List<Integer> seen = new ArrayList<>();
        String cursor = "";
        do {
            String page = body("/api/users/ada/tweets?cursor=" + cursor);
            seen.addAll(JsonPath.<List<Integer>>read(page, "$.items[*].id"));
            cursor = JsonPath.read(page, "$.nextCursor");
        } while (cursor != null);

        assertThat(seen).isEqualTo(expected);
    }

    @Test
    void doesNotRepeatTweetsWhenNewOnesArriveWhileScrolling() throws Exception {
        IntStream.range(0, 21).forEach(i -> tweets.create(ada, "tweet " + i, Tweets.NOON.plusSeconds(i)));
        String firstPage = body("/api/users/ada/tweets");

        tweets.create(ada, "breaking news", Tweets.NOON.plusSeconds(99));

        String secondPage = body("/api/users/ada/tweets?cursor=" + JsonPath.read(firstPage, "$.nextCursor"));
        assertThat(JsonPath.<List<String>>read(secondPage, "$.items[*].content")).containsExactly("tweet 0");
    }

    @Test
    void rejectsAForgedCursor() {
        assertThat(getAs(ada, "/api/users/ada/tweets?cursor=nonsense")).hasStatus(400);
    }

    @Test
    void answersNotFoundForAnUnknownUsername() {
        assertThat(getAs(ada, "/api/users/nobody/tweets")).hasStatus(404);
    }

    private String body(String path) throws UnsupportedEncodingException {
        return getAs(ada, path).getResponse().getContentAsString();
    }
}
