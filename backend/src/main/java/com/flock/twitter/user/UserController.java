package com.flock.twitter.user;

import com.flock.twitter.auth.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
class UserController {

    private final UserService userService;

    UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    List<UserSummary> search(@AuthenticationPrincipal AuthenticatedUser me,
                             @RequestParam(defaultValue = "") String query) {
        return userService.search(query, me.id());
    }

    /** "me" cannot clash with a username, because usernames have at least three characters. */
    @PutMapping("/me")
    AccountResponse updateProfile(@AuthenticationPrincipal AuthenticatedUser me,
                                  @Valid @RequestBody UpdateProfileRequest body) {
        return userService.updateProfile(me.id(), body);
    }

    @GetMapping("/{username}")
    ProfileResponse profile(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable String username) {
        return userService.profile(username, me.id());
    }
}
