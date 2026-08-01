package org.example.conference.adapter.out.planning;

import org.example.conference.adapter.out.planning.entity.PlanningSolutionEntity;
import org.example.conference.adapter.out.planning.entity.TalkEntity;
import org.example.conference.adapter.out.planning.entity.TimeslotEntity;
import org.example.conference.domain.*;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PersistenceOutAdapter")
class PersistenceOutAdapterTest {

    @Mock
    private PlanningSolutionRepository planningSolutionRepository;
    @Mock
    private TimeslotRepository timeslotRepository;
    @Mock
    private TalkRepository talkRepository;

    @InjectMocks
    private PersistenceOutAdapter sut;

    private static Timeslot timeslot(final long id, final String room, final int seats) {
        return new Timeslot(
                id, room, LocalTime.of(9, 0), LocalTime.of(10, 0), seats,
                null, false, false, null, null, null, null, null);
    }

    @Test
    @DisplayName("save should assemble a new aggregate with a shared timeslot instance and wired back-references")
    void save_shouldAssembleAggregateWhenSolutionSolved() {
        // given
        final Timeslot timeslot = timeslot(1L, "Room 1", 100);
        final Talk talk = new Talk(
                1L, Duration.ofMinutes(45), "Reactive Java", "Speaker 1",
                false, false, 40, null, null, null, timeslot, null, null, null, null,
                new Score(0, 0, -60, true),
                List.of(new ConstraintMatch("Minimize wasted seats", 0, 0, -60)));
        final PlanningSolution solution = new PlanningSolution(
                0L, List.of(timeslot), List.of(talk), null, null, null, null,
                new Score(0, 0, -60, true),
                List.of(new ConstraintMatch("Minimize wasted seats", 0, 0, -60)));

        when(planningSolutionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // when
        sut.save(solution);

        // then
        final ArgumentCaptor<PlanningSolutionEntity> captor = ArgumentCaptor.forClass(PlanningSolutionEntity.class);
        org.mockito.Mockito.verify(planningSolutionRepository).save(captor.capture());
        final PlanningSolutionEntity entity = captor.getValue();

        // new aggregate -> no assigned id, score flattened
        assertThat(entity.getId()).isNull();
        assertThat(entity.getHardScore()).isZero();
        assertThat(entity.getSoftScore()).isEqualTo(-60);

        // solution-level constraint matches point back to the solution
        assertThat(entity.getConstraintMatches()).singleElement()
                .satisfies(m -> assertThat(m.getPlanningSolution()).isSameAs(entity));

        // the talk references the exact same TimeslotEntity instance held by the solution
        final TalkEntity talkEntity = entity.getTalks().getFirst();
        final TimeslotEntity solutionTimeslot = entity.getTimeslots().getFirst();
        assertThat(talkEntity.getTimeslot()).isSameAs(solutionTimeslot);

        // back-references are wired for the foreign keys
        assertThat(talkEntity.getPlanningSolution()).isSameAs(entity);
        assertThat(solutionTimeslot.getPlanningSolution()).isSameAs(entity);
        assertThat(talkEntity.getConstraintMatches()).singleElement()
                .satisfies(m -> assertThat(m.getTalk()).isSameAs(talkEntity));
    }

    @Test
    @DisplayName("getLatest should map the newest entity returned by the repository")
    void getLatest_shouldMapNewestEntityWhenPresent() {
        // given
        final PlanningSolutionEntity entity = new PlanningSolutionEntity();
        entity.setId(42L);
        entity.setHardScore(0);
        entity.setSoftScore(-10);
        entity.setFeasible(true);
        when(planningSolutionRepository.findTopByOrderByIdDesc()).thenReturn(Optional.of(entity));

        // when
        final Optional<PlanningSolution> result = sut.getLatest();

        // then
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(42L);
        assertThat(result.get().getScore()).isEqualTo(new Score(0, 0, -10, true));
    }

    @Test
    @DisplayName("getLatest should return empty when no solution exists")
    void getLatest_shouldReturnEmptyWhenNoneExists() {
        // given
        when(planningSolutionRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());

        // when / then
        assertThat(sut.getLatest()).isEmpty();
    }
}
