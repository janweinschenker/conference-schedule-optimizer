package org.example.conference.adapter.out.planning;

import org.example.conference.adapter.out.planning.entity.ConstraintMatchEntity;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
        verify(planningSolutionRepository).save(captor.capture());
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

    // --- pinTalk: now reports the specific failure cause via PinResult instead of a bare Optional ---

    @Test
    @DisplayName("pinTalk should set the timeslot, timePreset and roomPreset and report success with the reloaded solution")
    void pinTalk_shouldSucceedWhenTalkAndTimeslotBelongToSameSolution() {
        // given
        final PlanningSolutionEntity solutionEntity = new PlanningSolutionEntity();
        solutionEntity.setId(1L);
        final TimeslotEntity timeslotEntity = TimeslotEntity.builder()
                .id(11L).room("Room 4").start(LocalTime.of(15, 0)).end(LocalTime.of(15, 45))
                .seats(200).planningSolution(solutionEntity).build();
        final TalkEntity talkEntity = TalkEntity.builder()
                .id(5L).title("Weiter gedacht").speaker("Ada Lovelace")
                .planningSolution(solutionEntity).build();
        when(talkRepository.findById(5L)).thenReturn(Optional.of(talkEntity));
        when(timeslotRepository.findById(11L)).thenReturn(Optional.of(timeslotEntity));
        when(talkRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(planningSolutionRepository.findById(1L)).thenReturn(Optional.of(solutionEntity));

        // when
        final PinResult result = sut.pinTalk(5L, 11L);

        // then
        final ArgumentCaptor<TalkEntity> captor = ArgumentCaptor.forClass(TalkEntity.class);
        verify(talkRepository).save(captor.capture());
        final TalkEntity saved = captor.getValue();
        // the FK makes the pin visible immediately in getLatest/UI/SSE...
        assertThat(saved.getTimeslot()).isSameAs(timeslotEntity);
        // ...while the presets are what actually survive the next solver run: the mapper to the solver
        // ignores talk.timeslot() entirely and only honours timePreset + roomPreset, so both must be
        // written from the target slot for the talk to stay pinned (and become immovable in Timefold).
        assertThat(saved.getTimePreset()).isEqualTo(LocalTime.of(15, 0));
        assertThat(saved.getRoomPreset()).isEqualTo("Room 4");
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.solution().getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("pinTalk should fail with TALK_NOT_FOUND and save nothing when the talk does not exist")
    void pinTalk_shouldFailWithTalkNotFoundWhenTalkMissing() {
        // given
        when(talkRepository.findById(99L)).thenReturn(Optional.empty());

        // when
        final PinResult result = sut.pinTalk(99L, 11L);

        // then
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.reason()).isEqualTo(PinFailureReason.TALK_NOT_FOUND);
        verify(talkRepository, never()).save(any());
    }

    @Test
    @DisplayName("pinTalk should fail with TIMESLOT_NOT_FOUND and save nothing when the timeslot does not exist")
    void pinTalk_shouldFailWithTimeslotNotFoundWhenTimeslotMissing() {
        // given
        final PlanningSolutionEntity solutionEntity = new PlanningSolutionEntity();
        solutionEntity.setId(1L);
        final TalkEntity talkEntity = TalkEntity.builder()
                .id(5L).planningSolution(solutionEntity).build();
        when(talkRepository.findById(5L)).thenReturn(Optional.of(talkEntity));
        when(timeslotRepository.findById(99L)).thenReturn(Optional.empty());

        // when
        final PinResult result = sut.pinTalk(5L, 99L);

        // then
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.reason()).isEqualTo(PinFailureReason.TIMESLOT_NOT_FOUND);
        verify(talkRepository, never()).save(any());
    }

    @Test
    @DisplayName("pinTalk should fail with DIFFERENT_SOLUTIONS when talk and timeslot belong to different solutions")
    void pinTalk_shouldFailWithDifferentSolutionsWhenCrossSolutionPin() {
        // given: pinning a talk to a slot from another plan is meaningless - the slot does not exist in
        // the talk's own schedule - so the adapter rejects it rather than corrupting the aggregate.
        final PlanningSolutionEntity solutionA = new PlanningSolutionEntity();
        solutionA.setId(1L);
        final PlanningSolutionEntity solutionB = new PlanningSolutionEntity();
        solutionB.setId(2L);
        final TalkEntity talkEntity = TalkEntity.builder()
                .id(5L).planningSolution(solutionA).build();
        final TimeslotEntity timeslotEntity = TimeslotEntity.builder()
                .id(11L).room("Room 4").start(LocalTime.of(15, 0)).planningSolution(solutionB).build();
        when(talkRepository.findById(5L)).thenReturn(Optional.of(talkEntity));
        when(timeslotRepository.findById(11L)).thenReturn(Optional.of(timeslotEntity));

        // when
        final PinResult result = sut.pinTalk(5L, 11L);

        // then
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.reason()).isEqualTo(PinFailureReason.DIFFERENT_SOLUTIONS);
        verify(talkRepository, never()).save(any());
    }

    @Test
    @DisplayName("pinTalk should fail with DIFFERENT_SOLUTIONS when the TALK is not attached to any solution")
    void pinTalk_shouldFailWithDifferentSolutionsWhenTalkHasNoPlanningSolution() {
        // given a talk whose planning_solution_id is null - the column is nullable, so an orphaned row
        // is representable, and these ids come straight from an AI agent. Membership cannot be verified,
        // so this is treated exactly like a mismatch (two orphans are NOT "the same solution").
        final PlanningSolutionEntity solutionEntity = new PlanningSolutionEntity();
        solutionEntity.setId(1L);
        final TalkEntity orphan = TalkEntity.builder().id(5L).build();
        final TimeslotEntity timeslotEntity = TimeslotEntity.builder()
                .id(11L).room("Room 4").start(LocalTime.of(15, 0))
                .planningSolution(solutionEntity).build();
        when(talkRepository.findById(5L)).thenReturn(Optional.of(orphan));
        when(timeslotRepository.findById(11L)).thenReturn(Optional.of(timeslotEntity));

        // when / then it must decline, not blow up
        final PinResult result = sut.pinTalk(5L, 11L);
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.reason()).isEqualTo(PinFailureReason.DIFFERENT_SOLUTIONS);
        verify(talkRepository, never()).save(any());
    }

    @Test
    @DisplayName("pinTalk should fail with DIFFERENT_SOLUTIONS when the TIMESLOT is not attached to any solution")
    void pinTalk_shouldFailWithDifferentSolutionsWhenTimeslotHasNoPlanningSolution() {
        // given the symmetric orphan: the talk belongs to a solution but the timeslot is orphaned. The
        // null-safety must hold on BOTH sides (a reviewer flagged the timeslot side as a coverage gap):
        // an orphan timeslot can never be "the same solution" as the talk, so this is DIFFERENT_SOLUTIONS.
        final PlanningSolutionEntity solutionEntity = new PlanningSolutionEntity();
        solutionEntity.setId(1L);
        final TalkEntity talkEntity = TalkEntity.builder()
                .id(5L).planningSolution(solutionEntity).build();
        final TimeslotEntity orphanTimeslot = TimeslotEntity.builder()
                .id(11L).room("Room 4").start(LocalTime.of(15, 0)).build();
        when(talkRepository.findById(5L)).thenReturn(Optional.of(talkEntity));
        when(timeslotRepository.findById(11L)).thenReturn(Optional.of(orphanTimeslot));

        // when / then it must decline, not blow up on timeslot.getPlanningSolution().getId()
        final PinResult result = sut.pinTalk(5L, 11L);
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.reason()).isEqualTo(PinFailureReason.DIFFERENT_SOLUTIONS);
        verify(talkRepository, never()).save(any());
    }

    // --- updateScore: writes a freshly recomputed score onto the EXISTING aggregate, in place ---

    @Test
    @DisplayName("updateScore should overwrite the solution and per-talk scores and replace their constraint matches in place")
    void updateScore_shouldOverwriteScoresAndReplaceMatchesOnExistingAggregate() {
        // given an existing aggregate carrying a STALE (feasible) score plus obsolete constraint
        // matches at both the solution level and on its single talk.
        final PlanningSolutionEntity existing = new PlanningSolutionEntity();
        existing.setId(1L);
        existing.setHardScore(0);
        existing.setMediumScore(0);
        existing.setSoftScore(-10);
        existing.setFeasible(true);
        existing.setConstraintMatches(new ArrayList<>(List.of(
                ConstraintMatchEntity.builder().constraintName("Minimize wasted seats").softScore(-10).build())));
        final TalkEntity talkEntity = TalkEntity.builder()
                .id(5L).title("Weiter gedacht").hardScore(0).mediumScore(0).softScore(-10).feasible(true)
                .planningSolution(existing)
                .constraintMatches(new ArrayList<>(List.of(
                        ConstraintMatchEntity.builder().constraintName("Minimize wasted seats").softScore(-10).build())))
                .build();
        existing.setTalks(new ArrayList<>(List.of(talkEntity)));
        when(planningSolutionRepository.findById(1L)).thenReturn(Optional.of(existing));

        // and a freshly re-scored domain solution: now infeasible because a pin exceeded room capacity.
        final Talk rescoredTalk = new Talk(
                5L, Duration.ofMinutes(45), "Weiter gedacht", "Ada Lovelace",
                false, false, 201, null, null, null, null, null, null, null, null,
                new Score(-1, 0, 0, false),
                List.of(new ConstraintMatch("Room capacity exceeded", -1, 0, 0)));
        final PlanningSolution rescored = new PlanningSolution(
                1L, List.of(), List.of(rescoredTalk), null, null, null, null,
                new Score(-1, 0, 0, false),
                List.of(new ConstraintMatch("Room capacity exceeded", -1, 0, 0)));

        // when
        final Optional<PlanningSolution> result = sut.updateScore(rescored);

        // then the SAME loaded aggregate is mutated in place (not a new insert): its id is unchanged
        // and its four score columns now reflect the recomputed, infeasible score.
        assertThat(existing.getId()).isEqualTo(1L);
        assertThat(existing.getHardScore()).isEqualTo(-1);
        assertThat(existing.getMediumScore()).isZero();
        assertThat(existing.getSoftScore()).isZero();
        assertThat(existing.getFeasible()).isFalse();

        // the solution-level constraint matches are REPLACED (orphanRemoval clears the old ones) and
        // point back at the solution.
        assertThat(existing.getConstraintMatches()).singleElement().satisfies(m -> {
            assertThat(m.getConstraintName()).isEqualTo("Room capacity exceeded");
            assertThat(m.getPlanningSolution()).isSameAs(existing);
        });

        // the talk's own score columns are overwritten and its matches replaced, wired back to the talk.
        assertThat(talkEntity.getHardScore()).isEqualTo(-1);
        assertThat(talkEntity.getSoftScore()).isZero();
        assertThat(talkEntity.getFeasible()).isFalse();
        assertThat(talkEntity.getConstraintMatches()).singleElement().satisfies(m -> {
            assertThat(m.getConstraintName()).isEqualTo("Room capacity exceeded");
            assertThat(m.getTalk()).isSameAs(talkEntity);
        });

        // the updated solution is returned so callers can publish it
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(1L);
        assertThat(result.get().getScore()).isEqualTo(new Score(-1, 0, 0, false));
    }

    @Test
    @DisplayName("updateScore should return empty when no solution has the given id")
    void updateScore_shouldReturnEmptyWhenSolutionDoesNotExist() {
        // given: mirrors the existing empty-Optional style of pinTalk's own not-found handling
        final PlanningSolution rescored = new PlanningSolution(
                404L, List.of(), List.of(), null, null, null, null,
                new Score(0, 0, -10, true), List.of());
        when(planningSolutionRepository.findById(404L)).thenReturn(Optional.empty());

        // when / then
        assertThat(sut.updateScore(rescored)).isEmpty();
    }

    // --- unpinTalk: clears the timeslot FK AND both presets, then reports success/failure like pinTalk ---

    @Test
    @DisplayName("unpinTalk should clear the timeslot, timePreset and roomPreset and report success with the reloaded solution")
    void unpinTalk_shouldClearTimeslotAndBothPresetsWhenTalkExists() {
        // given a currently pinned talk (timeslot FK plus both presets set). NB: the roomPreset being
        // cleared here may have originated from master data - dropping it too is the accepted semantic.
        final PlanningSolutionEntity solutionEntity = new PlanningSolutionEntity();
        solutionEntity.setId(1L);
        final TimeslotEntity timeslotEntity = TimeslotEntity.builder()
                .id(11L).room("Room 4").start(LocalTime.of(15, 0)).planningSolution(solutionEntity).build();
        final TalkEntity talkEntity = TalkEntity.builder()
                .id(5L).title("Weiter gedacht").timeslot(timeslotEntity)
                .timePreset(LocalTime.of(15, 0)).roomPreset("Room 4")
                .planningSolution(solutionEntity).build();
        when(talkRepository.findById(5L)).thenReturn(Optional.of(talkEntity));
        when(talkRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(planningSolutionRepository.findById(1L)).thenReturn(Optional.of(solutionEntity));

        // when
        final PinResult result = sut.unpinTalk(5L);

        // then the FK and both presets are wiped so the talk is free for the solver again
        final ArgumentCaptor<TalkEntity> captor = ArgumentCaptor.forClass(TalkEntity.class);
        verify(talkRepository).save(captor.capture());
        final TalkEntity saved = captor.getValue();
        assertThat(saved.getTimeslot()).isNull();
        assertThat(saved.getTimePreset()).isNull();
        assertThat(saved.getRoomPreset()).isNull();
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.solution().getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("unpinTalk should fail with TALK_NOT_FOUND and save nothing when the talk does not exist")
    void unpinTalk_shouldFailWithTalkNotFoundWhenTalkMissing() {
        // given
        when(talkRepository.findById(99L)).thenReturn(Optional.empty());

        // when
        final PinResult result = sut.unpinTalk(99L);

        // then
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.reason()).isEqualTo(PinFailureReason.TALK_NOT_FOUND);
        verify(talkRepository, never()).save(any());
    }
}
