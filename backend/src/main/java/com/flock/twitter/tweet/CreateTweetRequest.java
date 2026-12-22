package com.flock.twitter.tweet;

import com.flock.twitter.common.MaxCodePoints;
import com.flock.twitter.common.Text;
import org.springframework.web.multipart.MultipartFile;

/** Sent as a form, because it may carry a file. */
@TextOrImage
public record CreateTweetRequest(
        @MaxCodePoints(280)
        String content,

        Long replyToId,

        MultipartFile image) {

    public CreateTweetRequest {
        content = content == null ? "" : Text.clean(content);
        image = image == null || image.isEmpty() ? null : image;
    }
}
