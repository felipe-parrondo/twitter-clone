package com.flock.twitter.tweet;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.Optional;

interface TweetImageRepository extends Repository<TweetImage, Long> {

    @Modifying
    @Query(nativeQuery = true, value = "insert into tweet_images (tweet_id, jpeg) values (:tweetId, :jpeg)")
    void insert(long tweetId, byte[] jpeg);

    @Query("select jpeg from TweetImage where tweetId = :tweetId")
    Optional<byte[]> findJpeg(long tweetId);
}
