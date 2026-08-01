package org.example.conference.adapter.in.sse;

import lombok.RequiredArgsConstructor;
import org.example.conference.domain.SolutionChangedEvent;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Duration;

/**
 * Inbound adapter exposing a Server-Sent Events stream of {@link SolutionChangedEvent}s.
 *
 * <p>This controller is hand-written and deliberately kept out of the OpenAPI-generated API
 * submodule: the generator models {@code text/event-stream} poorly (it wants a concrete response
 * body type, not an open-ended {@link SseEmitter} stream), so generating it would produce an
 * awkward, wrong signature. Hand-writing it keeps the streaming contract honest.
 *
 * <p>It owns none of the fan-out logic &mdash; connection bookkeeping, broadcasting and liveness all
 * live in {@link SseEmitterRegistry}. This class only bridges the HTTP endpoint, the Spring event
 * bus and the scheduler to that registry.
 */
@RestController
@RequiredArgsConstructor
@NullMarked
public class SolutionEventsRestInAdapter {

    /**
     * Emitter lifetime. Kept short (5 minutes) on purpose: SSE clients auto-reconnect, so a bounded
     * timeout recycles connections and reclaims server resources rather than relying on clients to
     * ever close cleanly.
     */
    private static final long EMITTER_TIMEOUT_MILLIS = Duration.ofMinutes(5).toMillis();

    private final SseEmitterRegistry registry;

    /**
     * Opens a new SSE subscription. The returned emitter is registered with the registry so it
     * receives every subsequent broadcast until it completes, times out or errors.
     */
    @GetMapping(path = "/v1/planningsolution/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe() {
        final SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MILLIS);
        registry.add(emitter);
        return emitter;
    }

    /**
     * Bridges the in-process {@link SolutionChangedEvent} onto the SSE stream. Runs on whatever
     * thread published the event; the registry is thread-safe.
     */
    @EventListener
    public void onSolutionChanged(final SolutionChangedEvent event) {
        registry.broadcast(event);
    }

    /**
     * Keeps idle connections alive and prunes dead ones. 20s comfortably beats common proxy idle
     * timeouts while staying well inside the 5-minute emitter window.
     */
    @Scheduled(fixedRate = 20_000L)
    public void heartbeat() {
        registry.heartbeat();
    }
}
