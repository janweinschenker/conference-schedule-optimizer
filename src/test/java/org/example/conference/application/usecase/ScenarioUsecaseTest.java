package org.example.conference.application.usecase;

import org.example.conference.application.port.out.OptimizerOutPort;
import org.example.conference.application.port.out.PersistenceOutPort;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.ScenarioResult;
import org.example.conference.domain.Score;
import org.example.conference.domain.Talk;
import org.example.conference.domain.Timeslot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ScenarioUsecase")
class ScenarioUsecaseTest {

    @Mock
    private PersistenceOutPort persistenceOutPort;

    @Mock
    private OptimizerOutPort optimizerOutPort;

    @InjectMocks
    private ScenarioUsecase sut;

    private static Timeslot timeslot(final long id, final String room, final LocalTime start) {
        return new Timeslot(
                id, room, start, start.plusHours(1), 100,
                null, true, true, null, null, null, null, null);
    }

    private static Talk talk(final long id, final Timeslot assigned) {
        return new Talk(
                id, Duration.ofMinutes(45), "Talk " + id, "Speaker " + id,
                false, false, 10, null, null,
                null, assigned, null, null, null, null, null, null);
    }

    private static PlanningSolution solution(final List<Timeslot> timeslots, final List<Talk> talks,
                                             final Score score) {
        final PlanningSolution solution = new PlanningSolution();
        solution.setId(1L);
        solution.setTimeslots(timeslots);
        solution.setTalks(talks);
        solution.setScore(score);
        return solution;
    }

    @Test
    @DisplayName("whatIfMove_shouldPinTargetTalkToTimeslotAndReportImprovedDeltaWhenBetter")
    void whatIfMove_shouldPinTargetTalkAndReportDelta() {
        // given: talk 10 currently at 09:00; we ask to move it to the 10:00 slot
        final Timeslot nine = timeslot(1L, "Room 1", LocalTime.of(9, 0));
        final Timeslot ten = timeslot(2L, "Room 2", LocalTime.of(10, 0));
        final Talk moving = talk(10L, nine);
        final PlanningSolution baseline = solution(List.of(nine, ten), List.of(moving), new Score(0, 0, -60, true));

        final PlanningSolution resolved = solution(List.of(nine, ten), List.of(talk(10L, ten)), new Score(0, 0, -20, true));
        when(persistenceOutPort.getLatest()).thenReturn(Optional.of(baseline));
        final ArgumentCaptor<PlanningSolution> captor = ArgumentCaptor.forClass(PlanningSolution.class);
        when(optimizerOutPort.optimize(captor.capture())).thenReturn(resolved);

        // when
        final Optional<ScenarioResult> result = sut.whatIfMove(null, 10L, 2L);

        // then: the re-solved input pinned the moving talk to the 10:00 slot
        final Talk pinned = captor.getValue().getTalks().getFirst();
        assertThat(pinned.timePreset()).isEqualTo(LocalTime.of(10, 0));
        assertThat(pinned.roomPreset()).isEqualTo("Room 2");

        // and the result exposes baseline vs. scenario with a positive soft delta
        assertThat(result).isPresent();
        final ScenarioResult scenario = result.get();
        assertThat(scenario.talkId()).isEqualTo(10L);
        assertThat(scenario.targetTimeslotId()).isEqualTo(2L);
        assertThat(scenario.baseline().softScore()).isEqualTo(-60);
        assertThat(scenario.scenario().softScore()).isEqualTo(-20);
        assertThat(scenario.softDelta()).isEqualTo(40);
        assertThat(scenario.improved()).isTrue();
    }

    @Test
    @DisplayName("whatIfMove_shouldUseSolutionByIdWhenIdGiven")
    void whatIfMove_shouldUseSolutionById() {
        // given
        final Timeslot nine = timeslot(1L, "Room 1", LocalTime.of(9, 0));
        final Timeslot ten = timeslot(2L, "Room 2", LocalTime.of(10, 0));
        final PlanningSolution baseline = solution(List.of(nine, ten), List.of(talk(10L, nine)), new Score(0, 0, -60, true));
        final PlanningSolution resolved = solution(List.of(nine, ten), List.of(talk(10L, ten)), new Score(0, 0, -60, true));
        when(persistenceOutPort.getById(5L)).thenReturn(Optional.of(baseline));
        when(optimizerOutPort.optimize(org.mockito.ArgumentMatchers.any())).thenReturn(resolved);

        // when
        final Optional<ScenarioResult> result = sut.whatIfMove(5L, 10L, 2L);

        // then
        assertThat(result).isPresent();
        assertThat(result.get().improved()).isFalse();
    }

    @Test
    @DisplayName("whatIfMove_shouldReturnEmptyAndNotSolveWhenTimeslotMissing")
    void whatIfMove_shouldReturnEmptyWhenTimeslotMissing() {
        // given
        final Timeslot nine = timeslot(1L, "Room 1", LocalTime.of(9, 0));
        final PlanningSolution baseline = solution(List.of(nine), List.of(talk(10L, nine)), new Score(0, 0, -60, true));
        when(persistenceOutPort.getLatest()).thenReturn(Optional.of(baseline));

        // when: timeslot 99 does not exist
        final Optional<ScenarioResult> result = sut.whatIfMove(null, 10L, 99L);

        // then
        assertThat(result).isEmpty();
        verifyNoInteractions(optimizerOutPort);
    }

    @Test
    @DisplayName("whatIfMove_shouldReturnEmptyWhenNoSolutionExists")
    void whatIfMove_shouldReturnEmptyWhenNoSolution() {
        // given
        when(persistenceOutPort.getLatest()).thenReturn(Optional.empty());

        // when
        final Optional<ScenarioResult> result = sut.whatIfMove(null, 10L, 2L);

        // then
        assertThat(result).isEmpty();
        verifyNoInteractions(optimizerOutPort);
    }
}
