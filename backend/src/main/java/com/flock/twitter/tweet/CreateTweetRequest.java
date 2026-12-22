package com.flock.twitter.tweet;

import com.flock.twitter.common.MaxCodePoints;
import com.flock.twitter.common.Text;
import jakarta.validation.constraints.NotBlank;

public record CreateTweetRequest(
        @NotBlank(message = "Write something first")
        @MaxCodePoints(280)
        String content,

        Long replyToId) {

    public CreateTweetRequest {
        content = Text.clean(content);
    }
}
