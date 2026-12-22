package com.flock.twitter.support;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/** Reads server-sent events in the background, so that a test can wait for the next one. */
public class EventStream implements AutoCloseable {

    public static final String CLOSED = "closed";

    private final BlockingQueue<String> events = new LinkedBlockingQueue<>();
    private final Stream<String> lines;

    EventStream(Stream<String> lines) {
        this.lines = lines;
        Thread.ofVirtual().start(this::read);
    }

    /** The next event as "name: data", {@link #CLOSED} after the last, or null if nothing arrives in time. */
    public String next() throws InterruptedException {
        return events.poll(10, TimeUnit.SECONDS);
    }

    @Override
    public void close() {
        lines.close();
    }

    private void read() {
        String[] name = {""};
        try {
            lines.forEach(line -> {
                if (line.startsWith("event:")) {
                    name[0] = line.substring("event:".length());
                } else if (line.startsWith("data:")) {
                    events.add(name[0] + ": " + line.substring("data:".length()));
                }
            });
        } finally {
            events.add(CLOSED);
        }
    }
}
