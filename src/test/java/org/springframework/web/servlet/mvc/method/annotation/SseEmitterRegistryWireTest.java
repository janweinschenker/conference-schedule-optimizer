package org.springframework.web.servlet.mvc.method.annotation;

import org.example.conference.adapter.in.sse.SseEmitterRegistry;
import org.example.conference.domain.SolutionChangedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Real-wire regression test for {@link SseEmitterRegistry}.
 *
 * <p>The mock-based unit tests can only prove that {@code send(SseEventBuilder)} is called; they
 * never invoke {@code SseEventBuilder.build()}, which is where the shared-builder corruption lives.
 * This test drives <em>real</em> {@link SseEmitter}s wired to a capturing
 * {@link SseEmitter.Handler}, so {@code build()} actually runs and we can assert the exact bytes
 * every subscriber would receive.
 *
 * <p>It lives in {@code org.springframework.web.servlet.mvc.method.annotation} on purpose: that is
 * the only way to reach the package-private {@link SseEmitter#initialize(SseEmitter.Handler)} hook
 * needed to capture what the emitter writes to the wire without spinning up a full servlet container.
 *
 * <p>Against the previous implementation (one shared builder reused across every emitter) the second
 * subscriber's frame carried a stray trailing blank line and this test fails; with a fresh builder
 * per emitter every subscriber gets byte-identical output.
 */
@DisplayName("SseEmitterRegistry (real wire)")
class SseEmitterRegistryWireTest {

    private static final SolutionChangedEvent EVENT =
            new SolutionChangedEvent(1L, 0, 0, -10, true, Instant.parse("2026-08-01T12:00:00Z"));

    @Test
    @DisplayName("broadcast_shouldWriteByteIdenticalFramesToEverySubscriberRegardlessOfOrder")
    void broadcast_shouldWriteIdenticalWireBytesToEverySubscriber() throws IOException {
        // given three real emitters, each capturing its own wire output
        final SseEmitterRegistry registry = new SseEmitterRegistry();
        final CapturingHandler firstWire = new CapturingHandler();
        final CapturingHandler secondWire = new CapturingHandler();
        final CapturingHandler thirdWire = new CapturingHandler();
        registry.add(initialized(firstWire));
        registry.add(initialized(secondWire));
        registry.add(initialized(thirdWire));

        // when
        registry.broadcast(EVENT);

        // then every subscriber receives exactly the same frame...
        assertThat(secondWire.wire()).isEqualTo(firstWire.wire());
        assertThat(thirdWire.wire()).isEqualTo(firstWire.wire());

        // ...and the frame is terminated by a single blank line, with no accumulated extra newlines
        assertThat(firstWire.wire()).endsWith("\n\n");
        assertThat(secondWire.wire()).doesNotEndWith("\n\n\n");
        assertThat(thirdWire.wire()).doesNotEndWith("\n\n\n");
    }

    private static SseEmitter initialized(final CapturingHandler handler) throws IOException {
        final SseEmitter emitter = new SseEmitter();
        emitter.initialize(handler);
        return emitter;
    }

    /**
     * Minimal {@link SseEmitter.Handler} that reconstructs the textual wire payload by concatenating
     * every {@code DataWithMediaType} the emitter flushes.
     */
    private static final class CapturingHandler implements SseEmitter.Handler {

        private final List<String> parts = new ArrayList<>();

        String wire() {
            return String.join("", parts);
        }

        @Override
        public void send(final Object data, final MediaType mediaType) {
            parts.add(String.valueOf(data));
        }

        @Override
        public void send(final Set<SseEmitter.DataWithMediaType> items) {
            items.forEach(item -> parts.add(String.valueOf(item.getData())));
        }

        @Override
        public void complete() {
            // no-op
        }

        @Override
        public void completeWithError(final Throwable failure) {
            // no-op
        }

        @Override
        public void onTimeout(final Runnable callback) {
            // no-op
        }

        @Override
        public void onError(final Consumer<Throwable> callback) {
            // no-op
        }

        @Override
        public void onCompletion(final Runnable callback) {
            // no-op
        }
    }
}
