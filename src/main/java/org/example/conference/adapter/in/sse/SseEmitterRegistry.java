package org.example.conference.adapter.in.sse;

import lombok.extern.slf4j.Slf4j;
import org.example.conference.domain.SolutionChangedEvent;
import org.jspecify.annotations.NullMarked;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * Thread-safe registry of the currently connected SSE clients.
 *
 * <p>A {@link CopyOnWriteArrayList} is used deliberately: registrations (a client connecting) are
 * rare compared with broadcasts/heartbeats (iteration), and copy-on-write lets those iterations run
 * without locking and without {@code ConcurrentModificationException} even while an emitter evicts
 * itself from its completion/timeout callback on another thread.
 *
 * <p>Emitters are self-cleaning: a broken connection can only be discovered when a write to it
 * fails, so any {@code send} that throws causes the emitter to be evicted immediately (and its
 * async request finalized via {@link SseEmitter#completeWithError}) rather than retried forever.
 * This keeps a dead client from being spammed and from leaking either a registry slot or a held
 * servlet async request.
 *
 * <p>A {@link #MAX_CONCURRENT_EMITTERS cap} bounds how many connections are held at once, so a
 * misbehaving or malicious client cannot grow the registry without limit; excess subscribers are
 * completed with an error instead of being registered.
 */
@Component
@Slf4j
@NullMarked
public class SseEmitterRegistry {

    private static final String SOLUTION_CHANGED_EVENT = "solution-changed";

    /**
     * Upper bound on simultaneously held SSE connections. Each live emitter pins a servlet async
     * request and is written to on every heartbeat, so the count must be bounded; 200 is generous
     * for this internal planning tool while still protecting the container's thread/connection pool.
     *
     * <p>Enforcement is a deliberately lock-free check-then-add, so a simultaneous burst of
     * subscriptions may briefly admit a handful over the limit before settling. That is an accepted
     * trade-off: the overrun is small and self-correcting, and it keeps the hot broadcast path free
     * of locking.
     */
    static final int MAX_CONCURRENT_EMITTERS = 200;

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    /**
     * Registers an emitter and wires its lifecycle callbacks so it de-registers itself whenever the
     * connection completes, times out, or errors &mdash; no matter which thread that happens on.
     *
     * <p>If the registry is already at capacity the emitter is completed with an error and not
     * registered, so callers still receive a well-formed (if immediately closed) stream.
     */
    public void add(final SseEmitter emitter) {
        if (emitters.size() >= MAX_CONCURRENT_EMITTERS) {
            log.warn("Rejecting SSE subscription: already at capacity ({} concurrent emitters)",
                    MAX_CONCURRENT_EMITTERS);
            completeQuietly(emitter, new IllegalStateException("SSE subscriber limit reached"));
            return;
        }
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(throwable -> emitters.remove(emitter));
    }

    /**
     * Pushes the given change to every connected client as a named {@code solution-changed} event,
     * evicting any emitter whose write fails so a single dead client cannot block or repeat.
     *
     * <p>A fresh {@link SseEmitter.SseEventBuilder} is built per emitter: the builder is stateful and
     * mutates itself on every {@code build()}, so reusing one instance across emitters would append a
     * stray blank line to each successive subscriber's frame. The builder is cheap, so re-creating it
     * is the correct trade-off.
     */
    public void broadcast(final SolutionChangedEvent event) {
        emitters.forEach(emitter -> send(emitter, () -> SseEmitter.event()
                .name(SOLUTION_CHANGED_EVENT)
                .data(event)));
    }

    /**
     * Sends a comment-only keep-alive to each client so idle connections stay open (and dead ones are
     * detected and evicted) between real events.
     *
     * <p>Per the SSE specification a bare comment ({@code :ping}) dispatches no client-side event; it
     * is exactly and only what is needed to hold the connection open through proxies, which is the
     * sole purpose of the heartbeat. It deliberately carries no event name or data.
     */
    public void heartbeat() {
        emitters.forEach(emitter -> send(emitter, () -> SseEmitter.event().comment("ping")));
    }

    public int size() {
        return emitters.size();
    }

    private void send(final SseEmitter emitter, final Supplier<SseEmitter.SseEventBuilder> message) {
        try {
            emitter.send(message.get());
        } catch (final IOException | RuntimeException e) {
            log.debug("Evicting SSE emitter after failed send", e);
            emitters.remove(emitter);
            completeQuietly(emitter, e);
        }
    }

    /**
     * Finalizes the emitter's async request, swallowing any error raised because it has already
     * completed (the completion callback also removes it, which is idempotent on a copy-on-write list).
     */
    private void completeQuietly(final SseEmitter emitter, final Throwable cause) {
        try {
            emitter.completeWithError(cause);
        } catch (final RuntimeException alreadyDone) {
            log.trace("SSE emitter was already completed", alreadyDone);
        }
    }
}
