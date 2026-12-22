package com.flock.twitter.live;

import com.flock.twitter.auth.AuthenticatedUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
class LiveController {

    private final LiveConnections connections;

    LiveController(LiveConnections connections) {
        this.connections = connections;
    }

    /**
     * Stays open and sends two kinds of event: "tweet" with the id of a new tweet for the timeline, and
     * "notifications" when those have changed.
     */
    @GetMapping("/api/events")
    ResponseEntity<SseEmitter> events(@AuthenticationPrincipal AuthenticatedUser me) {
        return ResponseEntity.ok()
                .header("X-Accel-Buffering", "no") // nginx would otherwise hold events back
                .body(connections.open(me.id()));
    }
}
