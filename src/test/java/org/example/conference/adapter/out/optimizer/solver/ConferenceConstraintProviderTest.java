package org.example.conference.adapter.out.optimizer.solver;

import ai.timefold.solver.core.api.score.stream.test.ConstraintVerifier;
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
        // trailing nulls are the timePreset (spec 5) and roomPreset (new) fields TalkAssignment carries
        return new TalkAssignment(id, "Talk " + id, speaker, false, false, 10, false, timeslot, null, null);
    }

    private static TalkAssignment unscheduledTalk(final long id, final int favorites) {
        return new TalkAssignment(id, "Talk " + id, "Speaker " + id,
                false, false, favorites, false, null, null, null);
    }

    private static TalkAssignment unscheduledTalkRequiring(final long id, final boolean beamerRequired,
            final boolean flipchartRequired, final int favorites) {
        return new TalkAssignment(id, "Talk " + id, "Speaker " + id,
                beamerRequired, flipchartRequired, favorites, false, null, null, null);
    }

    private static TalkAssignment talkWithTimePreset(final long id, final LocalTime timePreset,
            final SolverTimeslot timeslot) {
        return new TalkAssignment(id, "Talk " + id, "Speaker " + id,
                false, false, 10, false, timeslot, timePreset, null);
    }

    private static TalkAssignment talkWithRoomPreset(final long id, final String roomPreset,
            final SolverTimeslot timeslot) {
        return new TalkAssignment(id, "Talk " + id, "Speaker " + id,
                false, false, 10, false, timeslot, null, roomPreset);
    }

    private static TalkAssignment talkWithBothPresets(final long id, final LocalTime timePreset,
            final String roomPreset, final SolverTimeslot timeslot) {
        return new TalkAssignment(id, "Talk " + id, "Speaker " + id,
                false, false, 10, false, timeslot, timePreset, roomPreset);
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

    // --- talkNotScheduled: over-booking must surface as unscheduled talks, penalized by favorites (MEDIUM) ---

    @Test
    @DisplayName("talkNotScheduled_shouldPenalizeUnscheduledTalkByItsFavorites")
    void talkNotScheduled_shouldPenalizeUnscheduledTalkByItsFavorites() {
        // given
        final TalkAssignment unscheduled = unscheduledTalk(1L, 10);

        // when / then
        constraintVerifier.verifyThat(ConferenceConstraintProvider::talkNotScheduled)
                .given(unscheduled)
                .penalizesBy(10);
    }

    @Test
    @DisplayName("talkNotScheduled_shouldNotPenalizeWhenTalkHasATimeslot")
    void talkNotScheduled_shouldNotPenalizeWhenTalkHasATimeslot() {
        // given
        final SolverTimeslot roomA = timeslot(1L, "Room A", NINE, TEN);
        final TalkAssignment scheduled = talk(1L, "Ada Lovelace", roomA);

        // when / then
        constraintVerifier.verifyThat(ConferenceConstraintProvider::talkNotScheduled)
                .given(scheduled)
                .penalizesBy(0);
    }

    @Test
    @DisplayName("talkNotScheduled_shouldPenalizeEachUnscheduledTalkByItsOwnFavoritesSoTheLeastWantedIsCut")
    void talkNotScheduled_shouldPenalizeEachUnscheduledTalkByItsOwnFavorites() {
        // given
        final TalkAssignment lessWanted = unscheduledTalk(1L, 3);
        final TalkAssignment moreWanted = unscheduledTalk(2L, 8);

        // when / then
        constraintVerifier.verifyThat(ConferenceConstraintProvider::talkNotScheduled)
                .given(lessWanted, moreWanted)
                .penalizesBy(11);
    }

    // --- existing constraints must ignore unassigned talks (forEach excludes them): no NPE, no spurious hard ---

    @Test
    @DisplayName("beamerRequired_shouldNotPenalizeUnscheduledTalkEvenIfItRequiresABeamer")
    void beamerRequired_shouldNotPenalizeUnscheduledTalk() {
        // given
        final TalkAssignment unscheduled = unscheduledTalkRequiring(1L, true, false, 10);

        // when / then
        constraintVerifier.verifyThat(ConferenceConstraintProvider::beamerRequired)
                .given(unscheduled)
                .penalizesBy(0);
    }

    @Test
    @DisplayName("flipchartRequired_shouldNotPenalizeUnscheduledTalkEvenIfItRequiresAFlipchart")
    void flipchartRequired_shouldNotPenalizeUnscheduledTalk() {
        // given
        final TalkAssignment unscheduled = unscheduledTalkRequiring(1L, false, true, 10);

        // when / then
        constraintVerifier.verifyThat(ConferenceConstraintProvider::flipchartRequired)
                .given(unscheduled)
                .penalizesBy(0);
    }

    @Test
    @DisplayName("roomCapacity_shouldNotPenalizeUnscheduledTalkEvenWhenHeavilyFavorited")
    void roomCapacity_shouldNotPenalizeUnscheduledTalk() {
        // given
        final TalkAssignment unscheduled = unscheduledTalk(1L, 10_000);

        // when / then
        constraintVerifier.verifyThat(ConferenceConstraintProvider::roomCapacity)
                .given(unscheduled)
                .penalizesBy(0);
    }

    @Test
    @DisplayName("timeslotConflict_shouldNotPenalizeTwoUnscheduledTalks")
    void timeslotConflict_shouldNotPenalizeTwoUnscheduledTalks() {
        // given
        final TalkAssignment firstUnscheduled = unscheduledTalk(1L, 10);
        final TalkAssignment secondUnscheduled = unscheduledTalk(2L, 10);

        // when / then
        constraintVerifier.verifyThat(ConferenceConstraintProvider::timeslotConflict)
                .given(firstUnscheduled, secondUnscheduled)
                .penalizesBy(0);
    }

    // --- timePresetHonored: a time-only preset is honored by a HARD constraint, not by pinning ---

    @Test
    @DisplayName("timePresetHonored_shouldPenalizeWhenAssignedSlotStartsAtADifferentTimeThanRequested")
    void timePresetHonored_shouldPenalizeWhenAssignedSlotStartDiffers() {
        // given
        final SolverTimeslot tenSlot = timeslot(1L, "Room A", TEN, ELEVEN);
        final TalkAssignment wantsNine = talkWithTimePreset(1L, NINE, tenSlot);

        // when / then
        constraintVerifier.verifyThat(ConferenceConstraintProvider::timePresetHonored)
                .given(wantsNine)
                .penalizesBy(1);
    }

    @Test
    @DisplayName("timePresetHonored_shouldNotPenalizeWhenAssignedSlotStartMatchesRequestedTime")
    void timePresetHonored_shouldNotPenalizeWhenStartMatches() {
        // given
        final SolverTimeslot nineSlot = timeslot(1L, "Room A", NINE, TEN);
        final TalkAssignment wantsNine = talkWithTimePreset(1L, NINE, nineSlot);

        // when / then
        constraintVerifier.verifyThat(ConferenceConstraintProvider::timePresetHonored)
                .given(wantsNine)
                .penalizesBy(0);
    }

    @Test
    @DisplayName("timePresetHonored_shouldNotPenalizeWhenTalkHasNoTimePreset")
    void timePresetHonored_shouldNotPenalizeWhenNoTimePreset() {
        // given
        final SolverTimeslot tenSlot = timeslot(1L, "Room A", TEN, ELEVEN);
        final TalkAssignment noPreset = talk(1L, "Ada Lovelace", tenSlot);

        // when / then
        constraintVerifier.verifyThat(ConferenceConstraintProvider::timePresetHonored)
                .given(noPreset)
                .penalizesBy(0);
    }

    @Test
    @DisplayName("timePresetHonored_shouldNotPenalizeWhenTalkCarriesATimePresetButIsUnassigned")
    void timePresetHonored_shouldNotPenalizeWhenUnassigned() {
        // given an over-booked conference leaves a preset-carrying talk without a timeslot
        final TalkAssignment unassignedWithPreset = talkWithTimePreset(1L, NINE, null);

        // when / then the constraint must ignore it rather than dereference the null timeslot
        constraintVerifier.verifyThat(ConferenceConstraintProvider::timePresetHonored)
                .given(unassignedWithPreset)
                .penalizesBy(0);
    }

    // --- timePresetHonored: the same hard constraint now also honors a room preset ---

    @Test
    @DisplayName("timePresetHonored_shouldNotPenalizeWhenAssignedRoomMatchesRequestedRoom")
    void timePresetHonored_shouldNotPenalizeWhenRoomMatches() {
        // given a room-only preset placed in exactly that room
        final SolverTimeslot roomA = timeslot(1L, "Room A", NINE, TEN);
        final TalkAssignment wantsRoomA = talkWithRoomPreset(1L, "Room A", roomA);

        // when / then
        constraintVerifier.verifyThat(ConferenceConstraintProvider::timePresetHonored)
                .given(wantsRoomA)
                .penalizesBy(0);
    }

    @Test
    @DisplayName("timePresetHonored_shouldPenalizeByOneWhenAssignedRoomDiffersFromRequestedRoom")
    void timePresetHonored_shouldPenalizeWhenRoomDiffers() {
        // given a room-only preset placed in a different room
        final SolverTimeslot roomA = timeslot(1L, "Room A", NINE, TEN);
        final TalkAssignment wantsRoomB = talkWithRoomPreset(1L, "Room B", roomA);

        // when / then only the room is unmet, so the penalty is 1
        constraintVerifier.verifyThat(ConferenceConstraintProvider::timePresetHonored)
                .given(wantsRoomB)
                .penalizesBy(1);
    }

    @Test
    @DisplayName("timePresetHonored_shouldNotPenalizeWhenRoomPresetIsNullBecauseTheRequestedRoomDoesNotExist")
    void timePresetHonored_shouldNotPenalizeWhenRoomPresetIsNull() {
        // given the mapper resolved a non-existent requested room to a null roomPreset (and no time preset)
        final SolverTimeslot roomA = timeslot(1L, "Room A", NINE, TEN);
        final TalkAssignment noResolvedRoom = talkWithRoomPreset(1L, null, roomA);

        // when / then a null room preset is simply not a room rule to enforce
        constraintVerifier.verifyThat(ConferenceConstraintProvider::timePresetHonored)
                .given(noResolvedRoom)
                .penalizesBy(0);
    }

    @Test
    @DisplayName("timePresetHonored_shouldPenalizeByTwoWhenBothTimeAndRoomAreViolated")
    void timePresetHonored_shouldPenalizeByTwoWhenBothViolated() {
        // given a talk wanting NINE in Room B but placed at TEN in Room A
        final SolverTimeslot tenRoomA = timeslot(1L, "Room A", TEN, ELEVEN);
        final TalkAssignment wantsNineRoomB = talkWithBothPresets(1L, NINE, "Room B", tenRoomA);

        // when / then both presets are unmet, so the penalty is 2
        constraintVerifier.verifyThat(ConferenceConstraintProvider::timePresetHonored)
                .given(wantsNineRoomB)
                .penalizesBy(2);
    }

    @Test
    @DisplayName("timePresetHonored_shouldPenalizeByOneWhenTimeMatchesButRoomIsViolated")
    void timePresetHonored_shouldPenalizeWhenTimeMatchesButRoomDiffers() {
        // given a talk wanting NINE in Room B but placed at NINE in Room A
        final SolverTimeslot nineRoomA = timeslot(1L, "Room A", NINE, TEN);
        final TalkAssignment wantsNineRoomB = talkWithBothPresets(1L, NINE, "Room B", nineRoomA);

        // when / then only the room is unmet, so the penalty is 1
        constraintVerifier.verifyThat(ConferenceConstraintProvider::timePresetHonored)
                .given(wantsNineRoomB)
                .penalizesBy(1);
    }

    @Test
    @DisplayName("timePresetHonored_shouldPenalizeByOneWhenRoomMatchesButTimeIsViolated")
    void timePresetHonored_shouldPenalizeWhenRoomMatchesButTimeDiffers() {
        // given a talk wanting NINE in Room A but placed at TEN in Room A
        final SolverTimeslot tenRoomA = timeslot(1L, "Room A", TEN, ELEVEN);
        final TalkAssignment wantsNineRoomA = talkWithBothPresets(1L, NINE, "Room A", tenRoomA);

        // when / then only the time is unmet, so the penalty is 1
        constraintVerifier.verifyThat(ConferenceConstraintProvider::timePresetHonored)
                .given(wantsNineRoomA)
                .penalizesBy(1);
    }

    @Test
    @DisplayName("timePresetHonored_shouldNotPenalizeWhenTalkCarriesARoomPresetButIsUnassigned")
    void timePresetHonored_shouldNotPenalizeWhenRoomPresetTalkIsUnassigned() {
        // given an over-booked conference leaves a room-preset-carrying talk without a timeslot
        final TalkAssignment unassignedWithRoomPreset = talkWithRoomPreset(1L, "Room A", null);

        // when / then the constraint must ignore it rather than dereference the null timeslot
        constraintVerifier.verifyThat(ConferenceConstraintProvider::timePresetHonored)
                .given(unassignedWithRoomPreset)
                .penalizesBy(0);
    }

    @Test
    @DisplayName("timePresetHonored_shouldNotPenalizeWhenBothTheRequestedTimeAndRoomAreMet")
    void timePresetHonored_shouldNotPenalizeWhenBothPresetsAreSatisfied() {
        // given a talk wanting NINE in Room A, placed at exactly NINE in Room A
        final SolverTimeslot nineRoomA = timeslot(1L, "Room A", NINE, TEN);
        final TalkAssignment wantsNineRoomA = talkWithBothPresets(1L, NINE, "Room A", nineRoomA);

        // when / then a fully honored request costs nothing
        constraintVerifier.verifyThat(ConferenceConstraintProvider::timePresetHonored)
                .given(wantsNineRoomA)
                .penalizesBy(0);
    }
}
