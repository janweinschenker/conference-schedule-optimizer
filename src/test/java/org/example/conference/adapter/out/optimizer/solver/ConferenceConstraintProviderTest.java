package org.example.conference.adapter.out.optimizer.solver;

import ai.timefold.solver.test.api.score.stream.ConstraintVerifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;

@DisplayName("ConferenceConstraintProvider")
class ConferenceConstraintProviderTest {

    private static final LocalTime NINE = LocalTime.of(9, 0);
    private static final LocalTime TEN = LocalTime.of(10, 0);
    private static final LocalTime ELEVEN = LocalTime.of(11, 0);

    private ConstraintVerifier<ConferenceConstraintProvider, ConferenceSolution> constraintVerifier;

    @BeforeEach
    void setUp() {
        constraintVerifier = ConstraintVerifier.build(
                new ConferenceConstraintProvider(), ConferenceSolution.class, TalkAssignment.class);
    }

    private static SolverTimeslot timeslot(final long id, final String room,
            final LocalTime start, final LocalTime end) {
        return new SolverTimeslot(id, room, start, end, 100, true, true);
    }

    private static TalkAssignment talk(final long id, final String speaker, final SolverTimeslot timeslot) {
        return new TalkAssignment(id, "Talk " + id, speaker, false, false, 10, false, timeslot);
    }

    @Test
    @DisplayName("speakerOverlap_shouldPenalizeWhenSameSpeakerHasOverlappingTimeslots")
    void speakerOverlap_shouldPenalizeWhenSameSpeakerHasOverlappingTimeslots() {
        // given
        final SolverTimeslot roomA = timeslot(1L, "Room A", NINE, TEN);
        final SolverTimeslot roomB = timeslot(2L, "Room B", NINE.plusMinutes(30), ELEVEN);
        final TalkAssignment first = talk(1L, "Ada Lovelace", roomA);
        final TalkAssignment second = talk(2L, "Ada Lovelace", roomB);

        // when / then
        constraintVerifier.verifyThat(ConferenceConstraintProvider::speakerOverlap)
                .given(first, second)
                .penalizesBy(1);
    }

    @Test
    @DisplayName("speakerOverlap_shouldNotPenalizeWhenSameSpeakerHasNonOverlappingTimeslots")
    void speakerOverlap_shouldNotPenalizeWhenSameSpeakerHasNonOverlappingTimeslots() {
        // given
        final SolverTimeslot roomA = timeslot(1L, "Room A", NINE, TEN);
        final SolverTimeslot roomB = timeslot(2L, "Room B", TEN, ELEVEN);
        final TalkAssignment first = talk(1L, "Ada Lovelace", roomA);
        final TalkAssignment second = talk(2L, "Ada Lovelace", roomB);

        // when / then
        constraintVerifier.verifyThat(ConferenceConstraintProvider::speakerOverlap)
                .given(first, second)
                .penalizesBy(0);
    }

    @Test
    @DisplayName("speakerOverlap_shouldNotPenalizeWhenDifferentSpeakersHaveOverlappingTimeslots")
    void speakerOverlap_shouldNotPenalizeWhenDifferentSpeakersHaveOverlappingTimeslots() {
        // given
        final SolverTimeslot roomA = timeslot(1L, "Room A", NINE, TEN);
        final SolverTimeslot roomB = timeslot(2L, "Room B", NINE.plusMinutes(30), ELEVEN);
        final TalkAssignment first = talk(1L, "Ada Lovelace", roomA);
        final TalkAssignment second = talk(2L, "Grace Hopper", roomB);

        // when / then
        constraintVerifier.verifyThat(ConferenceConstraintProvider::speakerOverlap)
                .given(first, second)
                .penalizesBy(0);
    }
}

