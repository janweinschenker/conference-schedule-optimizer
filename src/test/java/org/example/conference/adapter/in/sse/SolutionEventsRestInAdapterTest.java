package org.example.conference.adapter.in.sse;

import org.example.conference.domain.SolutionChangedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("SolutionEventsRestInAdapter")
class SolutionEventsRestInAdapterTest {

    private static final SolutionChangedEvent EVENT =
            new SolutionChangedEvent(1L, 0, 0, -10, true, Instant.parse("2026-08-01T12:00:00Z"));

    @Mock
    private SseEmitterRegistry registry;

    @InjectMocks
    private SolutionEventsRestInAdapter sut;

    @Test
    @DisplayName("subscribe_shouldReturnAnEmitterConfiguredWithAFiveMinuteTimeout")
    void subscribe_shouldConfigureFiveMinuteTimeout() {
        // when
        final SseEmitter emitter = sut.subscribe();

        // then
        assertThat(emitter.getTimeout()).isEqualTo(Duration.ofMinutes(5).toMillis());
    }

    @Test
    @DisplayName("subscribe_shouldRegisterTheReturnedEmitterWithTheRegistry")
    void subscribe_shouldRegisterTheEmitter() {
        // when
        final SseEmitter emitter = sut.subscribe();

        // then
        final ArgumentCaptor<SseEmitter> captor = ArgumentCaptor.forClass(SseEmitter.class);
        verify(registry).add(captor.capture());
        assertThat(captor.getValue()).isSameAs(emitter);
    }

    @Test
    @DisplayName("onSolutionChanged_shouldForwardTheEventToTheRegistryForBroadcasting")
    void onSolutionChanged_shouldBroadcastViaRegistry() {
        // when
        sut.onSolutionChanged(EVENT);

        // then
        verify(registry).broadcast(EVENT);
    }

    @Test
    @DisplayName("heartbeat_shouldSendToTheRegisteredEmittersViaTheRegistry")
    void heartbeat_shouldDelegateToRegistry() {
        // when
        sut.heartbeat();

        // then
        verify(registry).heartbeat();
    }
}
