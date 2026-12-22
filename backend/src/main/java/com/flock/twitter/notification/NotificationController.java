package com.flock.twitter.notification;

import com.flock.twitter.auth.AuthenticatedUser;
import com.flock.twitter.common.Cursor;
import com.flock.twitter.common.CursorPage;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
class NotificationController {

    private final NotificationService notificationService;

    NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    CursorPage<NotificationResponse> list(@AuthenticationPrincipal AuthenticatedUser me,
                                          @RequestParam(defaultValue = "") Cursor cursor) {
        return notificationService.list(me.id(), cursor);
    }

    @GetMapping("/unread-count")
    UnreadCount unreadCount(@AuthenticationPrincipal AuthenticatedUser me) {
        return new UnreadCount(notificationService.countUnread(me.id()));
    }

    /** Names the newest one shown, so that any arriving in the meantime stay unread. */
    @PostMapping("/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markRead(@AuthenticationPrincipal AuthenticatedUser me, @RequestBody MarkReadRequest body) {
        notificationService.markRead(me.id(), body.newestSeenId());
    }

    record UnreadCount(long count) {
    }

    record MarkReadRequest(long newestSeenId) {
    }
}
