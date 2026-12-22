package com.flock.twitter.tweet;

import com.flock.twitter.auth.AuthenticatedUser;
import com.flock.twitter.common.Cursor;
import com.flock.twitter.common.CursorPage;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class TweetController {

    private final TweetService tweetService;

    TweetController(TweetService tweetService) {
        this.tweetService = tweetService;
    }

    @PostMapping("/tweets")
    @ResponseStatus(HttpStatus.CREATED)
    TweetResponse create(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody CreateTweetRequest body) {
        return tweetService.create(me.id(), body);
    }

    @DeleteMapping("/tweets/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable long id) {
        tweetService.delete(me.id(), id);
    }

    @GetMapping("/tweets/{id}/thread")
    ThreadResponse thread(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable long id) {
        return tweetService.thread(id, me.id());
    }

    @GetMapping("/tweets/{id}/replies")
    CursorPage<TweetResponse> replies(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable long id,
                                      @RequestParam(defaultValue = "") Cursor cursor) {
        return tweetService.replies(id, me.id(), cursor);
    }

    @GetMapping("/timeline")
    CursorPage<TweetResponse> timeline(@AuthenticationPrincipal AuthenticatedUser me,
                                       @RequestParam(defaultValue = "") Cursor cursor) {
        return tweetService.timeline(me.id(), cursor);
    }

    @GetMapping("/users/{username}/tweets")
    CursorPage<TweetResponse> byAuthor(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable String username,
                                       @RequestParam(defaultValue = "") Cursor cursor) {
        return tweetService.byAuthor(username, me.id(), cursor);
    }
}
