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
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@DisplayName("SseEmitterRegistry")
class SseEmitterRegistryTest {

    private static final SolutionChangedEvent EVENT =
            new SolutionChangedEvent(1L, 0, 0, -10, true, Instant.parse("2026-08-01T12:00:00Z"));

    private final SseEmitterRegistry sut = new SseEmitterRegistry();

    @Test
    @DisplayName("size_shouldBeZeroForAFreshRegistry")
    void size_shouldBeZeroInitially() {
        // when / then
        assertThat(sut.size()).isZero();
    }

    @Test
    @DisplayName("add_shouldRegisterTheEmitterSoThatSizeReflectsIt")
    void add_shouldRegisterTheEmitter() {
        // given
        final SseEmitter emitter = mock(SseEmitter.class);

        // when
        sut.add(emitter);

        // then
        assertThat(sut.size()).isEqualTo(1);
    }

    @Test
    @DisplayName("add_shouldDeregisterTheEmitterWhenItCompletes")
    void add_shouldDeregisterOnCompletion() {
        // given
        final SseEmitter emitter = mock(SseEmitter.class);
        final ArgumentCaptor<Runnable> onCompletion = ArgumentCaptor.forClass(Runnable.class);
        sut.add(emitter);
        verify(emitter).onCompletion(onCompletion.capture());

        // when
        onCompletion.getValue().run();

        // then
        assertThat(sut.size()).isZero();
    }

    @Test
    @DisplayName("broadcast_shouldSendANamedEventToEveryRegisteredEmitter")
    void broadcast_shouldSendToEveryEmitter() throws IOException {
        // given
        final SseEmitter first = mock(SseEmitter.class);
        final SseEmitter second = mock(SseEmitter.class);
        sut.add(first);
        sut.add(second);

        // when
        sut.broadcast(EVENT);

        // then
        verify(first).send(any(SseEmitter.SseEventBuilder.class));
        verify(second).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    @DisplayName("broadcast_shouldEvictAnEmitterWhoseSendThrowsSoItIsNotRetriedForever")
    void broadcast_shouldEvictFailingEmitter() throws IOException {
        // given
        final SseEmitter failing = mock(SseEmitter.class);
        final SseEmitter healthy = mock(SseEmitter.class);
        doThrow(new IOException("broken pipe")).when(failing).send(any(SseEmitter.SseEventBuilder.class));
        sut.add(failing);
        sut.add(healthy);

        // when
        sut.broadcast(EVENT);

        // then
        assertThat(sut.size()).isEqualTo(1);
    }

    @Test
    @DisplayName("broadcast_shouldStillReachHealthyEmittersWhenAnotherEmitterFails")
    void broadcast_shouldReachHealthyEmitterDespiteFailure() throws IOException {
        // given
        final SseEmitter failing = mock(SseEmitter.class);
        final SseEmitter healthy = mock(SseEmitter.class);
        doThrow(new IOException("broken pipe")).when(failing).send(any(SseEmitter.SseEventBuilder.class));
        sut.add(failing);
        sut.add(healthy);

        // when
        sut.broadcast(EVENT);

        // then
        verify(healthy).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    @DisplayName("heartbeat_shouldSendAPingToEveryRegisteredEmitter")
    void heartbeat_shouldSendToEveryEmitter() throws IOException {
        // given
        final SseEmitter first = mock(SseEmitter.class);
        final SseEmitter second = mock(SseEmitter.class);
        sut.add(first);
        sut.add(second);

        // when
        sut.heartbeat();

        // then
        verify(first).send(any(SseEmitter.SseEventBuilder.class));
        verify(second).send(any(SseEmitter.SseEventBuilder.class));
    }

    @Test
    @DisplayName("heartbeat_shouldEvictAnEmitterWhoseSendThrows")
    void heartbeat_shouldEvictFailingEmitter() throws IOException {
        // given
        final SseEmitter failing = mock(SseEmitter.class);
        final SseEmitter healthy = mock(SseEmitter.class);
        doThrow(new IOException("dead connection")).when(failing).send(any(SseEmitter.SseEventBuilder.class));
        sut.add(failing);
        sut.add(healthy);

        // when
        sut.heartbeat();

        // then
        assertThat(sut.size()).isEqualTo(1);
    }

    @Test
    @DisplayName("add_shouldBeThreadSafeUnderConcurrentAdds")
    void add_shouldBeThreadSafeUnderConcurrentAdds() throws InterruptedException {
        // given
        final int threads = 50;
        final ExecutorService executor = Executors.newFixedThreadPool(16);
        final CountDownLatch start = new CountDownLatch(1);
        final CountDownLatch done = new CountDownLatch(threads);

        // when
        IntStream.range(0, threads).forEach(i -> executor.submit(() -> {
            try {
                start.await();
                sut.add(mock(SseEmitter.class));
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                done.countDown();
            }
        }));
        start.countDown();
        final boolean completed = done.await(10, TimeUnit.SECONDS);
        executor.shutdownNow();

        // then
        assertThat(completed).isTrue();
        assertThat(sut.size()).isEqualTo(threads);
    }
}
