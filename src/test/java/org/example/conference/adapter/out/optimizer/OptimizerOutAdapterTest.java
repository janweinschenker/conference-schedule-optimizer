package org.example.conference.adapter.out.optimizer;

import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Talk;
import org.example.conference.domain.Timeslot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("OptimizerOutAdapter")
class OptimizerOutAdapterTest {

    private final OptimizerOutAdapter sut = new OptimizerOutAdapter();

    private static Timeslot timeslot(final long id, final String room, final int seats,
                                     final boolean beamer, final boolean flipchart) {
        return new Timeslot(
                id, room, LocalTime.of(9, 0), LocalTime.of(10, 0), seats,
                null, beamer, flipchart, null, null, null, null, null);
    }

    private static Talk talk(final long id, final String title, final int favorites,
                             final boolean beamerRequired, final boolean flipchartRequired) {
        return new Talk(
                id, Duration.ofMinutes(45), title, "Speaker " + id,
                beamerRequired, flipchartRequired, favorites,
                null, null, null, null, null, null, null, null, null, null);
    }

    private static Talk assignedTalk(final long id, final String title, final int favorites,
                                     final Timeslot timeslot) {
        return new Talk(
                id, Duration.ofMinutes(45), title, "Speaker " + id,
                false, false, favorites, null, null, null, timeslot,
                null, null, null, null, null, null);
    }

    @Test
    @DisplayName("optimize should assign every talk to a timeslot that satisfies all hard constraints")
    void optimize_shouldAssignFeasibleTimeslotsWhenSolvable() {
        // given
        final Timeslot smallRoom = timeslot(1L, "Room 1", 50, false, false);
        final Timeslot beamerRoom = timeslot(2L, "Room 2", 100, true, false);
        final Timeslot flipchartRoom = timeslot(3L, "Room 3", 80, false, true);
        final Timeslot bigRoom = timeslot(4L, "Room 4", 300, true, true);

        final Talk beamerTalk = talk(1L, "Reactive Java", 40, true, false);
        final Talk flipchartTalk = talk(2L, "Domain Modelling", 30, false, true);
        final Talk popularTalk = talk(3L, "AI Everywhere", 250, false, false);

        final PlanningSolution unsolved = new PlanningSolution(
                99L,
                List.of(smallRoom, beamerRoom, flipchartRoom, bigRoom),
                List.of(beamerTalk, flipchartTalk, popularTalk),
                null, null, null, null, null, null);

        // when
        final PlanningSolution solved = sut.optimize(unsolved);

        // then
        final Map<Long, Timeslot> assignments = solved.getTalks().stream()
                .collect(Collectors.toMap(Talk::id, Talk::timeslot));

        // every talk is assigned
        assertThat(solved.getTalks()).allSatisfy(t -> assertThat(t.timeslot()).isNotNull());

        // hard constraints are respected
        assertThat(assignments.get(1L).beamerAvailable()).isTrue();
        assertThat(assignments.get(2L).flipchartAvailable()).isTrue();
        assertThat(assignments.get(3L).seats()).isGreaterThanOrEqualTo(250);

        // no two talks share the same timeslot
        final List<Long> usedTimeslotIds = assignments.values().stream().map(Timeslot::id).toList();
        assertThat(usedTimeslotIds).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("optimize should expose the overall score and constraint matches for explainability")
    void optimize_shouldExposeScoreAndConstraintMatchesWhenSolved() {
        // given
        final Timeslot exactFit = timeslot(1L, "Room 1", 40, false, false);
        final Timeslot oversized = timeslot(2L, "Room 2", 500, false, false);

        final Talk talk = talk(1L, "Reactive Java", 40, false, false);

        final PlanningSolution unsolved = new PlanningSolution(
                99L,
                List.of(exactFit, oversized),
                List.of(talk),
                null, null, null, null, null, null);

        // when
        final PlanningSolution solved = sut.optimize(unsolved);

        // then
        // solution-level score is exposed and feasible
        assertThat(solved.getScore()).isNotNull();
        assertThat(solved.getScore().feasible()).isTrue();
        assertThat(solved.getScore().hardScore()).isZero();

        // solution-level constraint matches are exposed
        assertThat(solved.getConstraintMatches()).isNotNull();

        // the single talk is placed in the exact-fit room (no wasted seats), and its
        // per-talk score is exposed so we can explain the placement
        final Talk assigned = solved.getTalks().getFirst();
        assertThat(assigned.timeslot().id()).isEqualTo(1L);
        assertThat(assigned.score()).isNotNull();
        assertThat(assigned.score().softScore()).isZero();
        assertThat(assigned.constraintMatches()).isNotNull();
    }

    @Test
    @DisplayName("optimize should keep a pinned talk in its preset timeslot even when a better one exists")
    void optimize_shouldHonorPinWhenPresetMatchesTimeslot() {
        // given: an exact-fit room at 09:00 (the solver would normally prefer it) and an
        // oversized room ("Room 2") at 10:00; the talk is pinned to the 10:00 Room 2 slot (both a
        // time and a room preset are required to pin) and must stay there.
        final Timeslot exactFitNine = new Timeslot(
                1L, "Room 1", LocalTime.of(9, 0), LocalTime.of(10, 0), 40,
                null, false, false, null, null, null, null, null);
        final Timeslot oversizedTen = new Timeslot(
                2L, "Room 2", LocalTime.of(10, 0), LocalTime.of(11, 0), 500,
                null, false, false, null, null, null, null, null);

        final Talk pinnedTalk = new Talk(
                1L, Duration.ofMinutes(45), "Reactive Java", "Speaker 1",
                false, false, 40, LocalTime.of(10, 0), "Room 2",
                null, null, null, null, null, null, null, null);

        final PlanningSolution unsolved = new PlanningSolution(
                99L,
                List.of(exactFitNine, oversizedTen),
                List.of(pinnedTalk),
                null, null, null, null, null, null);

        // when
        final PlanningSolution solved = sut.optimize(unsolved);

        // then: the talk stays in its pinned 10:00 timeslot despite the wasted seats
        final Talk assigned = solved.getTalks().getFirst();
        assertThat(assigned.timeslot().id()).isEqualTo(2L);
        assertThat(assigned.timeslot().start()).isEqualTo(LocalTime.of(10, 0));
    }

    // --- score: recomputes the score of an already-assigned plan WITHOUT solving (no talk may move) ---

    @Test
    @DisplayName("score should leave every talk in its assigned timeslot instead of optimizing it away")
    void score_shouldKeepEveryTalkInItsAssignedTimeslotWithoutSolving() {
        // given a talk parked in an oversized room while an exact-fit room sits empty: a real solve
        // (optimize) would relocate it to the exact-fit slot to zero out the wasted-seats soft penalty.
        final Timeslot exactFit = timeslot(1L, "Room 1", 40, false, false);
        final Timeslot oversized = timeslot(2L, "Room 2", 500, false, false);
        final PlanningSolution assigned = new PlanningSolution(
                7L,
                List.of(exactFit, oversized),
                List.of(assignedTalk(1L, "Reactive Java", 40, oversized)),
                null, null, null, null, null, null);

        // when
        final PlanningSolution scored = sut.score(assigned);

        // then the talk MUST stay in the oversized slot (proving no Solver ran) and the soft penalty
        // for the wasted seats is reported rather than optimized away.
        final Talk talk = scored.getTalks().getFirst();
        assertThat(talk.timeslot()).isNotNull();
        assertThat(talk.timeslot().id()).isEqualTo(2L);
        assertThat(scored.getScore().feasible()).isTrue();
        assertThat(scored.getScore().softScore()).isNegative();
    }

    @Test
    @DisplayName("score should report an over-capacity assignment as infeasible instead of solving the violation away")
    void score_shouldReportInfeasibleWhenAnAssignmentExceedsRoomCapacity() {
        // given a talk with 201 favorites pinned into a 200-seat room, with a 300-seat room free next
        // to it. This is the exact bug: the saved plan violates the HARD "Room capacity exceeded" rule
        // (favorites > seats). A solve would move the talk into the 300-seat room and report feasible;
        // scoring must NOT - it must expose the violation on the assignment as it stands.
        final Timeslot tooSmall = timeslot(1L, "Room 1", 200, false, false);
        final Timeslot bigEnough = timeslot(2L, "Room 2", 300, false, false);
        final PlanningSolution assigned = new PlanningSolution(
                7L,
                List.of(tooSmall, bigEnough),
                List.of(assignedTalk(1L, "AI Everywhere", 201, tooSmall)),
                null, null, null, null, null, null);

        // when
        final PlanningSolution scored = sut.score(assigned);

        // then the hard score is negative and the plan is infeasible, and the talk is still in the
        // 200-seat room (a solver would have relocated it, so this pins down "score does not solve").
        assertThat(scored.getScore().hardScore()).isNegative();
        assertThat(scored.getScore().feasible()).isFalse();
        assertThat(scored.getTalks().getFirst().timeslot().id()).isEqualTo(1L);
    }

    @Test
    @DisplayName("score should keep preset-less but assigned talks assigned (anti-regression against toSolver)")
    void score_shouldNotUnassignAssignedTalksThatHaveNoPresets() {
        // given two talks already placed in fitting rooms, neither carrying any preset - the shape of a
        // plan the solver produced. Re-scoring naively via toSolver would present both as UNASSIGNED
        // (toSolver ignores talk.timeslot()) and bury the result under the medium "Talk left
        // unscheduled" penalty. Scoring via toAssignedSolver must keep them assigned.
        final Timeslot roomA = timeslot(1L, "Room 1", 100, false, false);
        final Timeslot roomB = timeslot(2L, "Room 2", 100, false, false);
        final PlanningSolution assigned = new PlanningSolution(
                7L,
                List.of(roomA, roomB),
                List.of(assignedTalk(1L, "Reactive Java", 40, roomA),
                        assignedTalk(2L, "Domain Modelling", 30, roomB)),
                null, null, null, null, null, null);

        // when
        final PlanningSolution scored = sut.score(assigned);

        // then no talk comes back unassigned, each keeps its own slot, and nothing is unscheduled
        assertThat(scored.getTalks()).allSatisfy(t -> assertThat(t.timeslot()).isNotNull());
        final Map<Long, Timeslot> byId = scored.getTalks().stream()
                .collect(Collectors.toMap(Talk::id, Talk::timeslot));
        assertThat(byId.get(1L).id()).isEqualTo(1L);
        assertThat(byId.get(2L).id()).isEqualTo(2L);
        assertThat(scored.getScore().mediumScore()).isZero();
    }
}
