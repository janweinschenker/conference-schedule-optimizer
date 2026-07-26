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
                null, null, null, null, null, null, null, null);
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
}
