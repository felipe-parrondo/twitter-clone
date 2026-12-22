package com.flock.twitter.tweet;

import com.flock.twitter.support.ApiTest;
import com.flock.twitter.support.Tweets;
import com.flock.twitter.user.User;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.io.UnsupportedEncodingException;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

class ReplyApiTest extends ApiTest {

    private User ada;
    private User grace;
    private long question;

    @BeforeEach
    void createATweet() {
        ada = accounts.create("ada");
        grace = accounts.create("grace");
        question = tweets.create(ada, "Tea or coffee?");
    }

    @Test
    void repliesToATweet() {
        assertThat(replyAs(grace, question, "Tea")).hasStatus(201).bodyJson().isLenientlyEqualTo("""
                {"content": "Tea", "author": {"username": "grace"}, "replyCount": 0,
                 "replyingTo": {"id": %d, "username": "ada"}}""".formatted(question));

        assertThat(getAs(ada, "/api/tweets/{id}/replies", question)).bodyJson().isLenientlyEqualTo("""
                {"items": [{"content": "Tea", "replyingTo": {"username": "ada"}}], "nextCursor": null}""");
        assertThat(getAs(ada, "/api/tweets/{id}/thread", question)).bodyJson()
                .extractingPath("$.tweet.replyCount").isEqualTo(1);
    }

    @Test
    void showsTheWholeConversationAboveATweet() {
        long tea = tweets.reply(grace, question, "Tea", Tweets.NOON.plusSeconds(1));
        long why = tweets.reply(ada, tea, "Why?", Tweets.NOON.plusSeconds(2));
        tweets.reply(grace, question, "Or cocoa", Tweets.NOON.plusSeconds(3)); // another branch
        tweets.reply(grace, why, "Biscuits", Tweets.NOON.plusSeconds(4)); // further down

        assertThat(getAs(ada, "/api/tweets/{id}/thread", why)).hasStatusOk().bodyJson()
                .hasPathSatisfying("$.ancestors[*].content", above ->
                        assertThat(above).asArray().containsExactly("Tea or coffee?", "Tea"))
                .isLenientlyEqualTo("""
                        {"tweet": {"content": "Why?", "replyCount": 1, "replyingTo": {"username": "grace"}}}""");
    }

    @Test
    void listsOnlyDirectRepliesNewestFirstAPageAtATime() throws Exception {
        IntStream.range(0, 21).forEach(i -> tweets.reply(grace, question, "reply " + i, Tweets.NOON.plusSeconds(i)));
        long latest = tweets.reply(ada, question, "latest", Tweets.NOON.plusSeconds(99));
        tweets.reply(grace, latest, "a reply to a reply", Tweets.NOON.plusSeconds(100));

        String first = body(getAs(ada, "/api/tweets/{id}/replies", question));
        String second = body(getAs(ada, "/api/tweets/{id}/replies?cursor={cursor}",
                question, JsonPath.read(first, "$.nextCursor")));

        assertThat(contents(first)).hasSize(20).startsWith("latest", "reply 20", "reply 19");
        assertThat(contents(second)).containsExactly("reply 1", "reply 0");
    }

    @Test
    void appearOnTheAuthorsProfileButNotOnTimelines() throws Exception {
        replyAs(ada, question, "Answering myself");

        assertThat(contents(body(getAs(ada, "/api/timeline")))).containsExactly("Tea or coffee?");
        assertThat(contents(body(getAs(ada, "/api/users/ada/tweets"))))
                .containsExactly("Answering myself", "Tea or coffee?");
    }

    @Test
    void disappearWithTheTweetTheyAnswer() {
        long tea = tweets.reply(grace, question, "Tea", Tweets.NOON);
        tweets.reply(ada, tea, "Why?", Tweets.NOON);
        tweets.create(grace, "Something else");

        assertThat(sendAs(ada, DELETE, "/api/tweets/" + question, "")).hasStatus(204);

        assertThat(jdbc.queryForList("select content from tweets", String.class)).containsExactly("Something else");
    }

    @Test
    void answersNotFoundForAMissingTweet() {
        assertThat(replyAs(ada, 0, "Hello?")).hasStatus(404)
                .bodyJson().extractingPath("$.detail").isEqualTo("That tweet no longer exists.");
        assertThat(getAs(ada, "/api/tweets/0/thread")).hasStatus(404);
    }

    @Test
    void needsALogin() {
        assertThat(send(GET, "/api/tweets/" + question + "/thread", "")).hasStatus(401);
        assertThat(send(GET, "/api/tweets/" + question + "/replies", "")).hasStatus(401);
    }

    private MvcTestResult replyAs(User author, long tweetId, String content) {
        return sendAs(author, POST, "/api/tweets", """
                {"content": "%s", "replyToId": %d}""".formatted(content, tweetId));
    }

    private static String body(MvcTestResult result) throws UnsupportedEncodingException {
        return result.getResponse().getContentAsString();
    }

    private static List<String> contents(String page) {
        return JsonPath.read(page, "$.items[*].content");
    }
}
