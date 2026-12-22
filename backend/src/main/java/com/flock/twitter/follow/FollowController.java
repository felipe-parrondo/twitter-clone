package com.flock.twitter.follow;

import com.flock.twitter.auth.AuthenticatedUser;
import com.flock.twitter.common.Cursor;
import com.flock.twitter.common.CursorPage;
import com.flock.twitter.user.UserSummary;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/{username}")
class FollowController {

    private final FollowService followService;

    FollowController(FollowService followService) {
        this.followService = followService;
    }

    @PutMapping("/follow")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void follow(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable String username) {
        followService.follow(me.id(), username);
    }

    @DeleteMapping("/follow")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unfollow(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable String username) {
        followService.unfollow(me.id(), username);
    }

    @GetMapping("/followers")
    CursorPage<UserSummary> followers(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable String username,
                                      @RequestParam(defaultValue = "") Cursor cursor) {
        return followService.followers(username, me.id(), cursor);
    }

    @GetMapping("/following")
    CursorPage<UserSummary> following(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable String username,
                                      @RequestParam(defaultValue = "") Cursor cursor) {
        return followService.following(username, me.id(), cursor);
    }
}
