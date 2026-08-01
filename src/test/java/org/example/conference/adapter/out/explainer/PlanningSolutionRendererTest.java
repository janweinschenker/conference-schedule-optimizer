package org.example.conference.adapter.out.explainer;

import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Score;
import org.example.conference.domain.Talk;
import org.example.conference.domain.Timeslot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("PlanningSolutionRenderer")
class PlanningSolutionRendererTest {

    private static final LocalTime NINE = LocalTime.of(9, 0);

    private static Timeslot timeslot(final long id, final String room) {
        return new Timeslot(
                id, room, NINE, NINE.plusHours(1), 120,
                null, true, true, null, null, null, null, null);
    }

    private static Talk talk(final LocalTime timePreset, final String roomPreset, final Timeslot assigned) {
        return new Talk(
                7L, Duration.ofMinutes(45), "HTTP/2 and beyond", "Jan W",
                true, false, 201, timePreset, roomPreset,
                null, assigned, null, null, null, null, new Score(0, 0, 0, true), List.of());
    }

    private static String renderTalkLine(final Talk talk) {
        final PlanningSolution solution = new PlanningSolution(
                1L, List.of(timeslot(1L, "Toucan")), List.of(talk),
                null, null, null, null, new Score(0, 0, 0, true), List.of());
        return PlanningSolutionRenderer.render(solution).lines()
                .filter(line -> line.startsWith("- Talk #7"))
                .findFirst()
                .orElseThrow();
    }

    @Test
    @DisplayName("render should state a room-only request so the model can explain a blocked move")
    void render_shouldStateRoomRequestWhenOnlyRoomIsPreset() {
        // given a talk that requested a room but no particular start time
        final Talk talk = talk(null, "Toucan", timeslot(1L, "Toucan"));

        // when
        final String line = renderTalkLine(talk);

        // then the room request must reach the model; omitting it would leave the model unable to
        // explain why the talk was not moved into an otherwise suitable free timeslot
        assertThat(line).contains("REQUESTED room 'Toucan'");
    }

    @Test
    @DisplayName("render should state a time-only request and say the room was left to the solver")
    void render_shouldStateTimeRequestWhenOnlyTimeIsPreset() {
        // given
        final Talk talk = talk(NINE, null, timeslot(1L, "Toucan"));

        // when
        final String line = renderTalkLine(talk);

        // then
        assertThat(line).contains("REQUESTED start time 09:00 (room chosen by the solver)");
    }

    @Test
    @DisplayName("render should state both parts of a combined request")
    void render_shouldStateBothWhenTimeAndRoomArePreset() {
        // given
        final Talk talk = talk(NINE, "Toucan", timeslot(1L, "Toucan"));

        // when
        final String line = renderTalkLine(talk);

        // then
        assertThat(line).contains("REQUESTED start time 09:00 in room 'Toucan'");
    }

    @Test
    @DisplayName("render should not claim a request when the talk asked for nothing")
    void render_shouldOmitRequestWhenNoPresetIsSet() {
        // given
        final Talk talk = talk(null, null, timeslot(1L, "Toucan"));

        // when
        final String line = renderTalkLine(talk);

        // then
        assertThat(line).doesNotContain("REQUESTED");
    }

    @Test
    @DisplayName("render should report a room request even when the talk was left unscheduled")
    void render_shouldStateRoomRequestWhenTalkIsUnassigned() {
        // given an over-booked conference left a room-requesting talk without a timeslot
        final Talk talk = talk(null, "Toucan", null);

        // when
        final String line = renderTalkLine(talk);

        // then both the request and the missing assignment must be visible
        assertThat(line).contains("REQUESTED room 'Toucan'");
        assertThat(line).contains("UNASSIGNED");
    }

    @Test
    @DisplayName("render should not describe a request as pinning, because it is enforced by a constraint")
    void render_shouldNotCallARequestPinnedWhenOnlyTimeIsPreset() {
        // given a time-only request, which is enforced by the hard constraint rather than by pinning
        final Talk talk = talk(NINE, null, timeslot(1L, "Toucan"));

        // when
        final String line = renderTalkLine(talk);

        // then calling it "pinned" would tell the model the solver could not have moved it
        assertThat(line).doesNotContain("PINNED");
    }

    @Test
    @DisplayName("render should mark a timeslot free when no talk occupies it")
    void render_shouldMarkTimeslotFreeWhenNoTalkIsAssignedToIt() {
        // given a two-timeslot conference where only the first slot is used
        final Timeslot used = timeslot(1L, "Toucan");
        final Timeslot empty = timeslot(2L, "Marketplace");
        final PlanningSolution solution = new PlanningSolution(
                1L, List.of(used, empty), List.of(talk(null, null, used)),
                null, null, null, null, new Score(0, 0, 0, true), List.of());

        // when
        final String rendered = PlanningSolutionRenderer.render(solution);

        // then availability is stated outright, so the model need not invert the talk mapping to
        // answer "was a suitable slot still free?"
        assertThat(line(rendered, "- Timeslot #2")).contains("FREE (no talk assigned)");
        assertThat(line(rendered, "- Timeslot #1")).contains("taken by talk #7 'HTTP/2 and beyond'");
    }

    @Test
    @DisplayName("render should mark every timeslot free when the solution has no assignments")
    void render_shouldMarkTimeslotFreeWhenTalkIsUnassigned() {
        // given a talk that was left unscheduled
        final PlanningSolution solution = new PlanningSolution(
                1L, List.of(timeslot(1L, "Toucan")), List.of(talk(null, "Toucan", null)),
                null, null, null, null, new Score(0, -201, 0, true), List.of());

        // when
        final String rendered = PlanningSolutionRenderer.render(solution);

        // then an unassigned talk must not make its requested room look occupied
        assertThat(line(rendered, "- Timeslot #1")).contains("FREE (no talk assigned)");
    }

    private static String line(final String rendered, final String prefix) {
        return rendered.lines().filter(l -> l.startsWith(prefix)).findFirst().orElseThrow();
    }
}
