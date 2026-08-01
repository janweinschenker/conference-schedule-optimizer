package org.example.conference.adapter.in.sse;

import org.example.conference.domain.SolutionChangedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Supplementary tests for {@link SseEmitterRegistry} covering the eviction/lifecycle and capacity
 * concerns raised in review, kept separate from the original behaviour spec so that file stays as the
 * authored contract.
 */
@DisplayName("SseEmitterRegistry (lifecycle & capacity)")
class SseEmitterRegistryLifecycleTest {

    private static final SolutionChangedEvent EVENT =
            new SolutionChangedEvent(1L, 0, 0, -10, true, Instant.parse("2026-08-01T12:00:00Z"));

    private final SseEmitterRegistry sut = new SseEmitterRegistry();

    @Test
    @DisplayName("add_shouldDeregisterTheEmitterWhenItTimesOut")
    void add_shouldDeregisterOnTimeout() {
        // given
        final SseEmitter emitter = mock(SseEmitter.class);
        final ArgumentCaptor<Runnable> onTimeout = ArgumentCaptor.forClass(Runnable.class);
        sut.add(emitter);
        verify(emitter).onTimeout(onTimeout.capture());

        // when
        onTimeout.getValue().run();

        // then
        assertThat(sut.size()).isZero();
    }

    @Test
    @DisplayName("add_shouldDeregisterTheEmitterWhenItErrors")
    @SuppressWarnings("unchecked")
    void add_shouldDeregisterOnError() {
        // given
        final SseEmitter emitter = mock(SseEmitter.class);
        final ArgumentCaptor<Consumer<Throwable>> onError = ArgumentCaptor.forClass(Consumer.class);
        sut.add(emitter);
        verify(emitter).onError(onError.capture());

        // when
        onError.getValue().accept(new IOException("boom"));

        // then
        assertThat(sut.size()).isZero();
    }

    @Test
    @DisplayName("broadcast_shouldCompleteAnEvictedEmitterSoItsAsyncRequestIsReleased")
    void broadcast_shouldCompleteEvictedEmitter() throws IOException {
        // given
        final SseEmitter failing = mock(SseEmitter.class);
        doThrow(new IOException("broken pipe")).when(failing).send(any(SseEmitter.SseEventBuilder.class));
        sut.add(failing);

        // when
        sut.broadcast(EVENT);

        // then
        verify(failing).completeWithError(any(IOException.class));
        assertThat(sut.size()).isZero();
    }

    @Test
    @DisplayName("heartbeat_shouldCompleteAnEvictedEmitterSoItsAsyncRequestIsReleased")
    void heartbeat_shouldCompleteEvictedEmitter() throws IOException {
        // given
        final SseEmitter failing = mock(SseEmitter.class);
        doThrow(new IOException("dead connection")).when(failing).send(any(SseEmitter.SseEventBuilder.class));
        sut.add(failing);

        // when
        sut.heartbeat();

        // then
        verify(failing).completeWithError(any(IOException.class));
        assertThat(sut.size()).isZero();
    }

    @Test
    @DisplayName("add_shouldRejectAndCompleteEmittersBeyondTheConcurrencyCap")
    void add_shouldRejectBeyondCap() {
        // given the registry filled to capacity
        IntStream.range(0, SseEmitterRegistry.MAX_CONCURRENT_EMITTERS)
                .forEach(i -> sut.add(mock(SseEmitter.class)));
        assertThat(sut.size()).isEqualTo(SseEmitterRegistry.MAX_CONCURRENT_EMITTERS);

        // when one more subscriber arrives
        final SseEmitter overflow = mock(SseEmitter.class);
        sut.add(overflow);

        // then it is not registered and is completed with an error instead
        assertThat(sut.size()).isEqualTo(SseEmitterRegistry.MAX_CONCURRENT_EMITTERS);
        verify(overflow).completeWithError(any(IllegalStateException.class));
    }

    @Test
    @DisplayName("broadcast_shouldBeSafeWhileEmittersAreConcurrentlyAdded")
    void broadcast_shouldBeSafeWhileAddingConcurrently() throws InterruptedException {
        // given a broadcaster hammering the registry while adders register new emitters
        final int adds = 100;
        final ExecutorService executor = Executors.newFixedThreadPool(8);
        final CountDownLatch start = new CountDownLatch(1);
        final CountDownLatch done = new CountDownLatch(adds + 1);

        executor.submit(() -> {
            try {
                start.await();
                for (int i = 0; i < 500; i++) {
                    sut.broadcast(EVENT); // iterates the live list; must not throw
                }
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                done.countDown();
            }
        });
        IntStream.range(0, adds).forEach(i -> executor.submit(() -> {
            try {
                start.await();
                sut.add(mock(SseEmitter.class));
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                done.countDown();
            }
        }));

        // when
        start.countDown();
        final boolean completed = done.await(10, TimeUnit.SECONDS);
        executor.shutdownNow();

        // then no ConcurrentModificationException and every emitter landed
        assertThat(completed).isTrue();
        assertThat(sut.size()).isEqualTo(adds);
    }
}
