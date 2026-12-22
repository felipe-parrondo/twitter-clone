package com.flock.twitter.seed;

import com.flock.twitter.support.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;

class SeederTest extends ApiTest {

    @Autowired
    private Seeder seeder;

    @Test
    void createsAnActiveCommunity() {
        assertThat(seeder.seed()).isTrue();

        assertThat(count("users")).isGreaterThanOrEqualTo(10);
        assertThat(count("users u where not exists (select 1 from tweets where author_id = u.id)")).isZero();
        assertThat(count("users u where not exists (select 1 from follows where follower_id = u.id)")).isZero();
        assertThat(count("users u where not exists (select 1 from likes where user_id = u.id)")).isZero();
        assertThat(count("tweets")).isGreaterThan(100);
        assertThat(count("likes l join tweets t on t.id = l.tweet_id where l.created_at < t.created_at"))
                .as("likes older than their tweet").isZero();
        assertThat(count("tweets where created_at > now()")).as("tweets from the future").isZero();
        assertThat(count("tweets where parent_id is not null")).as("replies").isGreaterThan(20);
        assertThat(count("tweets r join tweets p on p.id = r.parent_id where r.created_at < p.created_at"))
                .as("replies older than what they answer").isZero();
        assertThat(count("tweets join tweet_images on tweet_id = id where image_width > 0")).as("images").isEqualTo(3);
        assertThat(count("notifications where read_at is null")).isPositive();
    }

    @Test
    void letsTheDocumentedAccountLogIn() {
        seeder.seed();

        assertThat(send(HttpMethod.POST, "/api/auth/login", """
                {"email": "lucia@chirp.test", "password": "%s"}""".formatted(Seeder.PASSWORD))).hasStatusOk();
    }

    @Test
    void leavesADatabaseInUseAlone() {
        accounts.create("ada");

        assertThat(seeder.seed()).isFalse();
        assertThat(count("users")).isEqualTo(1);
        assertThat(count("tweets")).isZero();
    }

    private int count(String from) {
        return jdbc.queryForObject("select count(*) from " + from, Integer.class);
    }
}
