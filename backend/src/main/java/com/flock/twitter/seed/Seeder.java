package com.flock.twitter.seed;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Fills an empty database with people who tweet, talk, follow and like each other. The random numbers are
 * always the same, so everyone who runs it sees the same community.
 */
@Component
class Seeder {

    /** Shared by every seeded account, and documented in the README. For demonstration only. */
    static final String PASSWORD = "chirp-demo-2026";

    private static final Duration TWEETS_SPAN = Duration.ofDays(14);

    /** The start of the tweet that each image belongs to. */
    private static final Map<String, String> IMAGES = Map.of(
            "fog.jpg", "Fog this morning.",
            "staircase.jpg", "A good staircase",
            "whale.jpg", "A right whale surfaced");

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final JsonMapper json;
    private final Resource peopleFile;
    private final Resource conversationsFile;

    Seeder(JdbcTemplate jdbc, PasswordEncoder passwordEncoder, JsonMapper json,
           @Value("classpath:seed/people.json") Resource peopleFile,
           @Value("classpath:seed/conversations.json") Resource conversationsFile) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.json = json;
        this.peopleFile = peopleFile;
        this.conversationsFile = conversationsFile;
    }

    /** Returns false, and changes nothing, if anyone has an account already. */
    @Transactional
    public boolean seed() {
        if (jdbc.queryForObject("select exists(select 1 from users)", Boolean.class)) {
            return false;
        }
        Random random = new Random(2026);
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        List<Person> people = read(peopleFile, new TypeReference<>() {
        });

        List<Long> userIds = createUsers(people, now, random);
        List<SeededTweet> tweets = createTweets(people, userIds, now, random);
        addImages(tweets);
        createFollows(userIds, now, random);
        createLikes(userIds, tweets, now, random);
        createLikes(userIds, createConversations(tweets, now, random), now, random);
        createNotifications();
        return true;
    }

    private <T> T read(Resource file, TypeReference<T> type) {
        try (InputStream input = file.getInputStream()) {
            return json.readValue(input, type);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read the seed data", ex);
        }
    }

    private List<Long> createUsers(List<Person> people, Instant now, Random random) {
        String passwordHash = passwordEncoder.encode(PASSWORD);
        return people.stream().map(person -> jdbc.queryForObject("""
                        insert into users (email, username, display_name, bio, password_hash, created_at)
                        values (?, ?, ?, ?, ?, ?) returning id""", Long.class,
                person.username() + "@chirp.test", person.username(), person.displayName(), person.bio(),
                passwordHash, Timestamp.from(now.minus(Duration.ofDays(30 + random.nextInt(300)))))).toList();
    }

    private List<SeededTweet> createTweets(List<Person> people, List<Long> userIds, Instant now, Random random) {
        List<SeededTweet> tweets = new ArrayList<>();
        for (int i = 0; i < people.size(); i++) {
            // Each person's tweets keep the order they are written in, spread at random over the two weeks.
            List<String> contents = people.get(i).tweets();
            List<Instant> times = random.longs(contents.size(), 60, TWEETS_SPAN.toSeconds())
                    .mapToObj(now::minusSeconds).sorted().toList();
            for (int j = 0; j < contents.size(); j++) {
                long id = jdbc.queryForObject(
                        "insert into tweets (author_id, content, created_at) values (?, ?, ?) returning id",
                        Long.class, userIds.get(i), contents.get(j), Timestamp.from(times.get(j)));
                tweets.add(new SeededTweet(id, contents.get(j), times.get(j)));
            }
        }
        return tweets;
    }

    /** They were drawn for this project, so they are safe to share. */
    private void addImages(List<SeededTweet> tweets) {
        IMAGES.forEach((file, start) -> {
            long id = startingWith(start, tweets).id();
            try {
                byte[] jpeg = new ClassPathResource("seed/images/" + file).getContentAsByteArray();
                BufferedImage image = ImageIO.read(new ByteArrayInputStream(jpeg));
                jdbc.update("update tweets set image_width = ?, image_height = ? where id = ?",
                        image.getWidth(), image.getHeight(), id);
                jdbc.update("insert into tweet_images (tweet_id, jpeg) values (?, ?)", id, jpeg);
            } catch (IOException ex) {
                throw new IllegalStateException("Could not read the seed images", ex);
            }
        });
    }

    private static SeededTweet startingWith(String start, List<SeededTweet> tweets) {
        return tweets.stream().filter(tweet -> tweet.content().startsWith(start)).findFirst().orElseThrow();
    }

    private List<SeededTweet> createConversations(List<SeededTweet> tweets, Instant now, Random random) {
        List<SeededTweet> created = new ArrayList<>();
        for (Conversation conversation : read(conversationsFile, new TypeReference<List<Conversation>>() {
        })) {
            createReplies(startingWith(conversation.tweet(), tweets), conversation.replies(), now, random, created);
        }
        return created;
    }

    private void createReplies(SeededTweet parent, List<Reply> replies, Instant now, Random random,
                               List<SeededTweet> created) {
        for (Reply reply : replies) {
            // Within the hour, and early enough to leave time for replies to this one.
            long latest = Math.min(3600, Duration.between(parent.createdAt(), now).toSeconds() / 2);
            Instant repliedAt = parent.createdAt().plusSeconds(random.nextLong(1, latest));
            long id = jdbc.queryForObject("""
                            insert into tweets (author_id, parent_id, content, created_at)
                            select id, ?, ?, ? from users where username = ? returning id""", Long.class,
                    parent.id(), reply.text(), Timestamp.from(repliedAt), reply.from());
            SeededTweet tweet = new SeededTweet(id, reply.text(), repliedAt);
            created.add(tweet);
            createReplies(tweet, reply.replies(), now, random, created);
        }
    }

    private void createFollows(List<Long> userIds, Instant now, Random random) {
        List<Object[]> rows = new ArrayList<>();
        for (Long follower : userIds) {
            for (Long followee : userIds) {
                if (!follower.equals(followee) && random.nextDouble() < 0.55) {
                    Instant followedAt = now.minusSeconds(random.nextLong(60, Duration.ofDays(30).toSeconds()));
                    rows.add(new Object[]{follower, followee, Timestamp.from(followedAt)});
                }
            }
        }
        jdbc.batchUpdate("insert into follows (follower_id, followee_id, created_at) values (?, ?, ?)", rows);
    }

    private void createLikes(List<Long> userIds, List<SeededTweet> tweets, Instant now, Random random) {
        List<Object[]> rows = new ArrayList<>();
        for (SeededTweet tweet : tweets) {
            double appeal = random.nextDouble() * 0.8; // some tweets do much better than others
            long age = Duration.between(tweet.createdAt(), now).toSeconds();
            for (Long userId : userIds) {
                if (random.nextDouble() < appeal) {
                    rows.add(new Object[]{tweet.id(), userId, Timestamp.from(now.minusSeconds(random.nextLong(age)))});
                }
            }
        }
        jdbc.batchUpdate("insert into likes (tweet_id, user_id, created_at) values (?, ?, ?)", rows);
    }

    /** The ones the application would have sent. Those from before yesterday count as read. */
    private void createNotifications() {
        jdbc.update("""
                insert into notifications (recipient_id, actor_id, type, tweet_id, created_at, read_at)
                select recipient_id, actor_id, type, tweet_id, created_at,
                       case when created_at < now() - interval '1 day' then created_at end
                from (
                    select followee_id as recipient_id, follower_id as actor_id, 'FOLLOW' as type,
                           null::bigint as tweet_id, created_at
                    from follows
                    union all
                    select t.author_id, l.user_id, 'LIKE', t.id, l.created_at
                    from likes l join tweets t on t.id = l.tweet_id
                    where t.author_id <> l.user_id
                    union all
                    select parent.author_id, reply.author_id, 'REPLY', reply.id, reply.created_at
                    from tweets reply join tweets parent on parent.id = reply.parent_id
                    where parent.author_id <> reply.author_id
                ) as actions
                order by created_at
                """);
    }

    private record Person(String username, String displayName, String bio, List<String> tweets) {
    }

    /** Replies to the seeded tweet that starts with the given words. */
    private record Conversation(String tweet, List<Reply> replies) {
    }

    private record Reply(String from, String text, List<Reply> replies) {

        private Reply {
            replies = replies == null ? List.of() : replies;
        }
    }

    private record SeededTweet(long id, String content, Instant createdAt) {
    }
}
