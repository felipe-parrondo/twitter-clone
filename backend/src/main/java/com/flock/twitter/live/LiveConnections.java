package com.flock.twitter.live;

import com.flock.twitter.auth.AuthenticatedUser;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.event.LogoutSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter.SseEventBuilder;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The browsers that are listening for updates. They are remembered in memory, so with several instances of
 * the API each one would reach only its own.
 */
@Component
class LiveConnections {

    /** Browsers reconnect by themselves, which also checks that they are still logged in. */
    private static final Duration LIFETIME = Duration.ofMinutes(30);

    private final Map<Long, Set<SseEmitter>> byUser = new ConcurrentHashMap<>();

    SseEmitter open(long userId) {
        SseEmitter connection = new SseEmitter(LIFETIME.toMillis());
        connection.onTimeout(connection::complete);
        connection.onCompletion(() -> forget(userId, connection));
        byUser.compute(userId, (id, others) -> {
            Set<SseEmitter> connections = others == null ? ConcurrentHashMap.newKeySet() : others;
            connections.add(connection);
            return connections;
        });
        send(connection, SseEmitter.event().comment("connected")); // sends the headers right away
        return connection;
    }

    Set<Long> userIds() {
        return Set.copyOf(byUser.keySet());
    }

    void send(long userId, String event, Object data) {
        for (SseEmitter connection : byUser.getOrDefault(userId, Set.of())) {
            send(connection, SseEmitter.event().name(event).data(data.toString()));
        }
    }

    /** Stops proxies from closing quiet connections, and finds the browsers that left without a word. */
    @Scheduled(fixedRate = 25_000)
    void keepAlive() {
        byUser.values().forEach(connections -> connections.forEach(
                connection -> send(connection, SseEmitter.event().comment("still here"))));
    }

    /** Someone's other devices are still logged in, and reconnect. */
    @EventListener
    void on(LogoutSuccessEvent event) {
        AuthenticatedUser user = (AuthenticatedUser) event.getAuthentication().getPrincipal();
        byUser.getOrDefault(user.id(), Set.of()).forEach(SseEmitter::complete);
    }

    /** Open connections would otherwise hold up a shutdown. */
    @EventListener(ContextClosedEvent.class)
    void closeAll() {
        byUser.values().forEach(connections -> connections.forEach(SseEmitter::complete));
    }

    private void forget(long userId, SseEmitter connection) {
        byUser.computeIfPresent(userId, (id, connections) -> {
            connections.remove(connection);
            return connections.isEmpty() ? null : connections;
        });
    }

    private static void send(SseEmitter connection, SseEventBuilder event) {
        try {
            connection.send(event);
        } catch (IOException | IllegalStateException ex) {
            // The browser is gone. The server notices too, and completes the connection.
        }
    }
}
