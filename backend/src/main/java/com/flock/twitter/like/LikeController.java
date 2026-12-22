package com.flock.twitter.like;

import com.flock.twitter.auth.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tweets/{id}/like")
class LikeController {

    private final LikeService likeService;

    LikeController(LikeService likeService) {
        this.likeService = likeService;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void like(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable long id) {
        likeService.like(me.id(), id);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unlike(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable long id) {
        likeService.unlike(me.id(), id);
    }
}
