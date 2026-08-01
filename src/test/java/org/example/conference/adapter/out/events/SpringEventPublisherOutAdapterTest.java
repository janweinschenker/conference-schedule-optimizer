package org.example.conference.adapter.out.events;

import org.example.conference.application.port.out.SolutionEventOutPort;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Score;
import org.example.conference.domain.SolutionChangedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("SpringEventPublisherOutAdapter")
class SpringEventPublisherOutAdapterTest {

    @Mock
    private ApplicationEventPublisher applicationEventPublisher;

    @InjectMocks
    private SpringEventPublisherOutAdapter sut;

    @Test
    @DisplayName("adapter_shouldImplementTheSolutionEventOutPort")
    void adapter_shouldImplementTheOutPort() {
        // given / when / then
        assertThat(sut).isInstanceOf(SolutionEventOutPort.class);
    }

    @Test
    @DisplayName("solutionSaved_shouldMapTheSolutionToAChangedEventAndPublishIt")
    void solutionSaved_shouldMapAndPublish() {
        // given: a feasible solution that left one talk unscheduled (a medium-level penalty)
        final PlanningSolution solution = new PlanningSolution();
        solution.setId(99L);
        solution.setScore(new Score(0, -7, -50, true));

        // when
        sut.solutionSaved(solution);

        // then
        final ArgumentCaptor<SolutionChangedEvent> captor = ArgumentCaptor.forClass(SolutionChangedEvent.class);
        verify(applicationEventPublisher).publishEvent(captor.capture());
        final SolutionChangedEvent event = captor.getValue();
        assertThat(event.solutionId()).isEqualTo(99L);
        assertThat(event.hardScore()).isEqualTo(0);
        assertThat(event.mediumScore()).isEqualTo(-7);
        assertThat(event.softScore()).isEqualTo(-50);
        assertThat(event.feasible()).isTrue();
        assertThat(event.occurredAt()).isNotNull();
    }

    @Test
    @DisplayName("solutionSaved_shouldPropagateAnInfeasibleScore")
    void solutionSaved_shouldPropagateInfeasibleScore() {
        // given
        final PlanningSolution solution = new PlanningSolution();
        solution.setId(3L);
        solution.setScore(new Score(-2, 0, -100, false));

        // when
        sut.solutionSaved(solution);

        // then
        final ArgumentCaptor<SolutionChangedEvent> captor = ArgumentCaptor.forClass(SolutionChangedEvent.class);
        verify(applicationEventPublisher).publishEvent(captor.capture());
        final SolutionChangedEvent event = captor.getValue();
        assertThat(event.hardScore()).isEqualTo(-2);
        assertThat(event.mediumScore()).isEqualTo(0);
        assertThat(event.softScore()).isEqualTo(-100);
        assertThat(event.feasible()).isFalse();
    }

    @Test
    @DisplayName("solutionSaved_shouldHandleANullScoreGracefullyAndStillPublishTheEvent")
    void solutionSaved_shouldHandleNullScore() {
        // given
        final PlanningSolution solution = new PlanningSolution();
        solution.setId(5L);
        solution.setScore(null);

        // when / then
        assertThatCode(() -> sut.solutionSaved(solution)).doesNotThrowAnyException();

        // then
        final ArgumentCaptor<SolutionChangedEvent> captor = ArgumentCaptor.forClass(SolutionChangedEvent.class);
        verify(applicationEventPublisher).publishEvent(captor.capture());
        final SolutionChangedEvent event = captor.getValue();
        assertThat(event.solutionId()).isEqualTo(5L);
        assertThat(event.hardScore()).isEqualTo(0);
        assertThat(event.mediumScore()).isEqualTo(0);
        assertThat(event.softScore()).isEqualTo(0);
        assertThat(event.feasible()).isFalse();
        assertThat(event.occurredAt()).isNotNull();
    }
}
