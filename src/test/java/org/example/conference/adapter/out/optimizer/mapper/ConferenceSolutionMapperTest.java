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

    // --- toAssignedSolver: seeds each assignment from talk.timeslot() so a saved plan can be re-scored ---

    private static Talk assignedTalk(final long id, final Timeslot timeslot,
                                     final LocalTime timePreset, final String roomPreset) {
        return new Talk(
                id, Duration.ofMinutes(45), "Talk " + id, "Speaker " + id,
                false, false, 10, timePreset, roomPreset,
                null, timeslot, null, null, null, null, null, null);
    }

    private static Map<Long, TalkAssignment> mapAssigned(final List<Timeslot> timeslots, final List<Talk> talks) {
        final PlanningSolution assigned = new PlanningSolution(
                1L, timeslots, talks, null, null, null, null, null, null);
        final ConferenceSolution solver = ConferenceSolutionMapper.toAssignedSolver(assigned);
        return solver.getTalks().stream()
                .collect(Collectors.toMap(TalkAssignment::getId, Function.identity()));
    }

    @Test
    @DisplayName("toAssignedSolver seeds the timeslot from an already-assigned talk that carries no presets")
    void toAssignedSolver_shouldSeedTimeslotFromAssignedTalkWhenNoPresets() {
        // given a talk that was previously assigned to the 10:00 slot but carries NO presets - exactly
        // the shape of a saved plan whose talks were placed by the solver, not by a manual pin.
        final Timeslot nine = timeslot(1L, "Room 1", NINE);
        final Timeslot ten = timeslot(2L, "Room 2", TEN);

        // when
        final Map<Long, TalkAssignment> assignments =
                mapAssigned(List.of(nine, ten), List.of(assignedTalk(7L, ten, null, null)));

        // then the assignment is seeded from talk.timeslot() (matched by id), NOT left unassigned; the
        // regression this pins down is that toSolver would have returned a null timeslot here, making
        // the talk look unscheduled and wrecking the re-scored result.
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.getTimeslot()).isNotNull();
        assertThat(assignment.getTimeslot().getId()).isEqualTo(2L);
        // no presets -> not pinned (pinning still comes from matchPreset, i.e. both presets set)
        assertThat(assignment.isPinned()).isFalse();
    }

    @Test
    @DisplayName("toAssignedSolver contrasts with toSolver: the same preset-less talk is unassigned by toSolver but seeded here")
    void toAssignedSolver_shouldSeedWhereToSolverWouldLeaveUnassigned() {
        // given the identical preset-less-but-assigned talk fed to BOTH mappers
        final Timeslot nine = timeslot(1L, "Room 1", NINE);
        final Timeslot ten = timeslot(2L, "Room 2", TEN);
        final Talk assigned = assignedTalk(7L, ten, null, null);

        // when
        final TalkAssignment viaToSolver = solve(List.of(nine, ten), List.of(assigned)).get(7L);
        final TalkAssignment viaToAssigned = mapAssigned(List.of(nine, ten), List.of(assigned)).get(7L);

        // then toSolver ignores talk.timeslot() (derives only from presets) and leaves it unassigned,
        // while toAssignedSolver seeds the previously chosen slot so the plan can be re-scored in place.
        assertThat(viaToSolver.getTimeslot()).isNull();
        assertThat(viaToAssigned.getTimeslot()).isNotNull();
        assertThat(viaToAssigned.getTimeslot().getId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("toAssignedSolver leaves a talk unassigned when its timeslot is null")
    void toAssignedSolver_shouldLeaveUnassignedWhenTalkTimeslotIsNull() {
        // given a talk with neither an assigned timeslot nor presets (an over-booked / dropped talk)
        final Timeslot nine = timeslot(1L, "Room 1", NINE);

        // when
        final Map<Long, TalkAssignment> assignments =
                mapAssigned(List.of(nine), List.of(assignedTalk(7L, null, null, null)));

        // then it stays unassigned
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.getTimeslot()).isNull();
        assertThat(assignment.isPinned()).isFalse();
    }

    @Test
    @DisplayName("toAssignedSolver leaves a talk unassigned when its timeslot id is absent from the list")
    void toAssignedSolver_shouldLeaveUnassignedWhenTimeslotIdIsForeign() {
        // given a talk carrying a NON-null timeslot whose id (99) belongs to no timeslot in the
        // solution - a stale or foreign id, e.g. left over from a slot that was removed by a re-plan.
        final Timeslot nine = timeslot(1L, "Room 1", NINE);
        final Timeslot foreign = timeslot(99L, "Ghost Room", TEN);

        // when
        final Map<Long, TalkAssignment> assignments =
                mapAssigned(List.of(nine), List.of(assignedTalk(7L, foreign, null, null)));

        // then matchTimeslotById finds no match and degrades to null (unassigned) rather than throwing
        // or seeding a phantom slot; the talk is simply scored as unscheduled. Pinning down this branch
        // stops a future refactor of matchTimeslotById from silently changing that behaviour.
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.getTimeslot()).isNull();
        assertThat(assignment.isPinned()).isFalse();
    }

    @Test
    @DisplayName("toAssignedSolver still pins from both presets exactly like toSolver")
    void toAssignedSolver_shouldStillPinWhenBothPresetsSet() {
        // given a talk assigned to the 09:00 Room B slot AND carrying both a time and a room preset for
        // it - a manual pin. isPinned() must still be driven by matchPreset (both presets set).
        final Timeslot nineRoomA = timeslot(1L, "Room A", NINE);
        final Timeslot nineRoomB = timeslot(2L, "Room B", NINE);

        // when
        final Map<Long, TalkAssignment> assignments = mapAssigned(
                List.of(nineRoomA, nineRoomB), List.of(assignedTalk(7L, nineRoomB, NINE, "Room B")));

        // then
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.isPinned()).isTrue();
        assertThat(assignment.getTimeslot().getId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("toAssignedSolver resolves the room preset unchanged (pass-through when the room exists)")
    void toAssignedSolver_shouldResolveRoomPresetUnchanged() {
        // given an assigned talk whose only preset is a room that exists in the conference
        final Timeslot nineRoomA = timeslot(1L, "Room A", NINE);
        final Timeslot tenRoomB = timeslot(2L, "Room B", TEN);

        // when
        final Map<Long, TalkAssignment> assignments = mapAssigned(
                List.of(nineRoomA, tenRoomB), List.of(assignedTalk(7L, nineRoomA, null, "Room A")));

        // then the room preset survives (resolveRoomPreset unchanged), the assignment is seeded from the
        // talk's own timeslot, and a room-only preset does not pin.
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.getRoomPreset()).isEqualTo("Room A");
        assertThat(assignment.getTimeslot().getId()).isEqualTo(1L);
        assertThat(assignment.isPinned()).isFalse();
    }

    @Test
    @DisplayName("toAssignedSolver drops a room preset that names no existing room, like toSolver")
    void toAssignedSolver_shouldResolveRoomPresetToNullWhenRoomAbsent() {
        // given an assigned talk requesting a room the conference does not offer
        final Timeslot nineRoomA = timeslot(1L, "Room A", NINE);

        // when
        final Map<Long, TalkAssignment> assignments =
                mapAssigned(List.of(nineRoomA), List.of(assignedTalk(7L, nineRoomA, null, "Room Z")));

        // then the bogus room is resolved away to null at mapping time, unchanged from toSolver
        assertThat(assignments.get(7L).getRoomPreset()).isNull();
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

    // --- roomPreset resolution: resolved at mapping time, exposed via TalkAssignment#getRoomPreset ---

    @Test
    @DisplayName("passes a room preset through to the assignment when a timeslot has that room")
    void toSolver_shouldPassThroughRoomPresetWhenATimeslotHasThatRoom() {
        // given a room-only preset naming a room that exists in the conference
        final Timeslot nineRoomA = timeslot(1L, "Room A", NINE);
        final Timeslot tenRoomB = timeslot(2L, "Room B", TEN);

        // when
        final Map<Long, TalkAssignment> assignments =
                solve(List.of(nineRoomA, tenRoomB), List.of(talk(7L, null, "Room A")));

        // then the room preset survives mapping so the constraint can enforce it
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.getRoomPreset()).isEqualTo("Room A");
    }

    @Test
    @DisplayName("resolves a room preset to null when no timeslot has that room")
    void toSolver_shouldResolveRoomPresetToNullWhenNoTimeslotHasThatRoom() {
        // given a room preset naming a room absent from the conference
        final Timeslot nineRoomA = timeslot(1L, "Room A", NINE);

        // when
        final Map<Long, TalkAssignment> assignments =
                solve(List.of(nineRoomA), List.of(talk(7L, null, "Room Z")));

        // then the non-existent room is ignored by dropping it to null at mapping time
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.getRoomPreset()).isNull();
    }

    @Test
    @DisplayName("keeps the room preset null when the talk has no room preset")
    void toSolver_shouldKeepRoomPresetNullWhenTalkHasNoRoomPreset() {
        // given a talk carrying only a time preset
        final Timeslot nineRoomA = timeslot(1L, "Room A", NINE);

        // when
        final Map<Long, TalkAssignment> assignments =
                solve(List.of(nineRoomA), List.of(talk(7L, NINE, null)));

        // then
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.getRoomPreset()).isNull();
    }

    @Test
    @DisplayName("still pins a talk to the slot matching both presets and carries the room preset through")
    void toSolver_shouldStillPinAndCarryRoomPresetWhenBothTimeAndRoomMatch() {
        // given a talk preset to both an existing start time and room (existing pinning behaviour)
        final Timeslot nineRoomA = timeslot(1L, "Room A", NINE);
        final Timeslot nineRoomB = timeslot(2L, "Room B", NINE);

        // when
        final Map<Long, TalkAssignment> assignments =
                solve(List.of(nineRoomA, nineRoomB), List.of(talk(7L, NINE, "Room B")));

        // then pinning is unchanged and the room preset is still passed through
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.isPinned()).isTrue();
        assertThat(assignment.getTimeslot().getId()).isEqualTo(2L);
        assertThat(assignment.getRoomPreset()).isEqualTo("Room B");
    }

    @Test
    @DisplayName("still enforces a genuine time preset when the requested room does not exist")
    void toSolver_shouldKeepTimePresetEnforceableWhenRequestedRoomDoesNotExist() {
        // given a talk requesting an existing start time but a room the conference does not have
        final Timeslot nineRoomA = timeslot(1L, "Room A", NINE);
        final Timeslot tenRoomA = timeslot(2L, "Room A", TEN);

        // when
        final Map<Long, TalkAssignment> assignments =
                solve(List.of(nineRoomA, tenRoomA), List.of(talk(7L, NINE, "Room Z")));

        // then the bogus room is dropped, but the time preset survives so the constraint still
        // enforces it. This is the case that rules out an ifExists guard inside the shared
        // constraint: that would discard the whole talk and silently forgive its time violation.
        final TalkAssignment assignment = assignments.get(7L);
        assertThat(assignment.getRoomPreset()).isNull();
        assertThat(assignment.getTimePreset()).isEqualTo(NINE);
        assertThat(assignment.isPinned()).isFalse();
    }
}
