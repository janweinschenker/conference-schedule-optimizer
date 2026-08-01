package org.example.conference.adapter.out.optimizer.mapper;

import org.example.conference.adapter.out.optimizer.solver.ConferenceSolution;
import org.example.conference.adapter.out.optimizer.solver.TalkAssignment;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Talk;
import org.example.conference.domain.Timeslot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ConferenceSolutionMapper – preset pinning")
class ConferenceSolutionMapperTest {

    private static final LocalTime NINE = LocalTime.of(9, 0);
    private static final LocalTime TEN = LocalTime.of(10, 0);

    private static Timeslot timeslot(final long id, final String room, final LocalTime start) {
        return new Timeslot(
                id, room, start, start.plusHours(1), 100,
                null, true, true, null, null, null, null, null);
    }

    private static Talk talk(final long id, final LocalTime timePreset, final String roomPreset) {
        return new Talk(
                id, Duration.ofMinutes(45), "Talk " + id, "Speaker " + id,
                false, false, 10, timePreset, roomPreset,
                null, null, null, null, null, null, null, null);
    }

    private static Map<Long, TalkAssignment> solve(final List<Timeslot> timeslots, final List<Talk> talks) {
        final PlanningSolution unsolved = new PlanningSolution(
                1L, timeslots, talks, null, null, null, null, null, null);
        final ConferenceSolution solver = ConferenceSolutionMapper.toSolver(unsolved);
        return solver.getTalks().stream()
                .collect(Collectors.toMap(TalkAssignment::getId, Function.identity()));
    }

    @Test
    @DisplayName("does not pin a talk when only the start time is preset (room left to the solver)")
    void toSolver_shouldNotPinWhenOnlyStartTimeIsPreset() {
        // given
        final Timeslot nine = timeslot(1L, "Room 1", NINE);
        final Timeslot ten = timeslot(2L, "Room 2", TEN);

        // when
        final Map<Long, TalkAssignment> assignments =
                solve(List.of(nine, ten), List.of(talk(7L, TEN, null)));

        // then
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.isPinned()).isFalse();
        assertThat(assignment.getTimeslot()).isNull();
    }

    @Test
    @DisplayName("does not pin either of two talks preset to the same start time with no room preset")
    void toSolver_shouldNotPinTwoTalksSharingAStartTimePresetWithoutRoomPreset() {
        // given
        final Timeslot nineRoomA = timeslot(1L, "Room A", NINE);
        final Timeslot nineRoomB = timeslot(2L, "Room B", NINE);
        final List<Talk> talks = List.of(talk(7L, NINE, null), talk(8L, NINE, null));

        // when
        final Map<Long, TalkAssignment> assignments = solve(List.of(nineRoomA, nineRoomB), talks);

        // then
        assertThat(assignments.get(7L).isPinned()).isFalse();
        assertThat(assignments.get(7L).getTimeslot()).isNull();
        assertThat(assignments.get(8L).isPinned()).isFalse();
        assertThat(assignments.get(8L).getTimeslot()).isNull();
    }

    @Test
    @DisplayName("pins a talk to the timeslot matching both start time and room")
    void toSolver_shouldPinByStartTimeAndRoomWhenRoomPresetGiven() {
        // given
        final Timeslot nineRoomA = timeslot(1L, "Room A", NINE);
        final Timeslot nineRoomB = timeslot(2L, "Room B", NINE);

        // when
        final Map<Long, TalkAssignment> assignments =
                solve(List.of(nineRoomA, nineRoomB), List.of(talk(7L, NINE, "Room B")));

        // then
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.isPinned()).isTrue();
        assertThat(assignment.getTimeslot().getId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("ignores the preset when no timeslot has the preset start time")
    void toSolver_shouldNotPinWhenStartTimeHasNoMatch() {
        // given
        final Timeslot nine = timeslot(1L, "Room 1", NINE);

        // when
        final Map<Long, TalkAssignment> assignments =
                solve(List.of(nine), List.of(talk(7L, TEN, null)));

        // then
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.isPinned()).isFalse();
        assertThat(assignment.getTimeslot()).isNull();
    }

    @Test
    @DisplayName("ignores the preset when the start time matches but the preset room does not")
    void toSolver_shouldNotPinWhenRoomPresetHasNoMatch() {
        // given
        final Timeslot nineRoomA = timeslot(1L, "Room A", NINE);

        // when
        final Map<Long, TalkAssignment> assignments =
                solve(List.of(nineRoomA), List.of(talk(7L, NINE, "Room Z")));

        // then
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.isPinned()).isFalse();
        assertThat(assignment.getTimeslot()).isNull();
    }

    @Test
    @DisplayName("does not pin a talk that has no time preset")
    void toSolver_shouldNotPinWhenNoTimePreset() {
        // given
        final Timeslot nine = timeslot(1L, "Room 1", NINE);

        // when
        final Map<Long, TalkAssignment> assignments =
                solve(List.of(nine), List.of(talk(7L, null, "Room 1")));

        // then
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.isPinned()).isFalse();
        assertThat(assignment.getTimeslot()).isNull();
    }
}
