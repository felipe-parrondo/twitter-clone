package com.flock.twitter.live;

import com.flock.twitter.support.Accounts;
import com.flock.twitter.support.ApiTest;
import com.flock.twitter.support.Browser;
import com.flock.twitter.support.EventStream;
import com.flock.twitter.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.PUT;

/** Over real HTTP, because a stream that stays open is the point. */
class LiveUpdatesTest extends ApiTest {

    private User ada;
    private User grace;
    private Browser browser;

    @BeforeEach
    void logGraceIn() throws Exception {
        ada = accounts.create("ada");
        grace = accounts.create("grace");
        browser = new Browser(port);
        browser.logIn("grace@example.com", Accounts.PASSWORD);
    }

    @Test
    void tellsFollowersAboutANewTweet() throws Exception {
        sendAs(grace, PUT, "/api/users/ada/follow", "");

        try (EventStream events = browser.events()) {
            assertThat(tweetAs(ada, "Hello")).hasStatus(201);

            assertThat(events.next()).isEqualTo("tweet: " + newestTweetId());
        }
    }

    /** Ada follows Grace at the end only to cause an event, which shows that no other came before it. */
    @Test
    void staysQuietAboutTweetsThatAreNotForTheTimeline() throws Exception {
        User margaret = accounts.create("margaret");
        sendAs(grace, PUT, "/api/users/ada/follow", "");
        long tweet = tweets.create(margaret, "Not followed");

        try (EventStream events = browser.events()) {
            tweetAs(margaret, "Not followed either");
            tweetAs(ada, "A reply", tweet, null);
            tweetAs(ada, "x".repeat(281));
            sendAs(ada, PUT, "/api/users/grace/follow", "");

            assertThat(events.next()).isEqualTo("notifications: changed");
        }
    }

    @Test
    void tellsPeopleWhenTheirNotificationsChange() throws Exception {
        try (EventStream events = browser.events(); EventStream otherTab = browser.events()) {
            sendAs(ada, PUT, "/api/users/grace/follow", "");
            assertThat(events.next()).isEqualTo("notifications: changed");
            assertThat(otherTab.next()).isEqualTo("notifications: changed");

            sendAs(ada, DELETE, "/api/users/grace/follow", "");
            assertThat(events.next()).isEqualTo("notifications: changed");
        }
    }

    @Test
    void stopsWhenSomeoneLogsOut() throws Exception {
        try (EventStream events = browser.events()) {
            assertThat(browser.post("/api/auth/logout", "").statusCode()).isEqualTo(204);

            assertThat(events.next()).isEqualTo(EventStream.CLOSED);
        }
        assertThat(browser.get("/api/events").statusCode()).isEqualTo(401);
    }

    private long newestTweetId() {
        return jdbc.queryForObject("select max(id) from tweets", Long.class);
    }
}
