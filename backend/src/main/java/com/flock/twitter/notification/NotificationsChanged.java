package com.flock.twitter.notification;

/** Published when someone gets a notification, or loses one because its cause was undone. */
public record NotificationsChanged(long recipientId) {
}
