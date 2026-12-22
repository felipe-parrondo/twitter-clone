package com.flock.twitter.auth;

import com.flock.twitter.common.MaxBytes;
import com.flock.twitter.common.MaxCodePoints;
import com.flock.twitter.common.Text;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Enter your email")
        @Email(regexp = "|.+@.+\\..+", message = "Enter a valid email") // blank is @NotBlank's to report
        @Size(max = 254, message = "Use {max} characters or fewer")
        String email,

        @NotNull(message = "Choose a username")
        @Pattern(regexp = "[a-z0-9_]{3,15}", message = "Use 3 to 15 letters, numbers or underscores")
        String username,

        @NotBlank(message = "Enter your name")
        @MaxCodePoints(50)
        String displayName,

        @NotNull(message = "Choose a password")
        @Size(min = 8, message = "Use at least {min} characters")
        @MaxBytes(value = 72, message = "Use a shorter password")
        String password) {

    public RegisterRequest {
        email = Text.cleanLowerCase(email);
        username = Text.cleanLowerCase(username);
        displayName = Text.clean(displayName);
    }
}
