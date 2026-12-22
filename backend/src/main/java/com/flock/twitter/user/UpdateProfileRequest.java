package com.flock.twitter.user;

import com.flock.twitter.common.MaxCodePoints;
import com.flock.twitter.common.Text;
import jakarta.validation.constraints.NotBlank;

public record UpdateProfileRequest(
        @NotBlank(message = "Enter your name")
        @MaxCodePoints(50)
        String displayName,

        @MaxCodePoints(160)
        String bio) {

    public UpdateProfileRequest {
        displayName = Text.clean(displayName);
        bio = bio == null ? "" : Text.clean(bio);
    }
}
