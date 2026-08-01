package org.example.conference.adapter.out.explainer;

import org.example.conference.domain.ConstraintMatch;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Score;
import org.example.conference.domain.Talk;
import org.example.conference.domain.Timeslot;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Renders a {@link PlanningSolution} into a compact, self-contained text block that is embedded into
 * the system prompt so the GenAI model can reason about the concrete schedule, its score and the
 * constraint matches that explain each talk's placement.
 */
final class PlanningSolutionRenderer {

    private PlanningSolutionRenderer() {
    }

    static String render(final PlanningSolution solution) {
        final StringBuilder sb = new StringBuilder(512);

        sb.append("Planning solution id: ")
                .append(solution.getId())
                .append('\n');
        sb.append("Overall score: ").append(renderScore(solution.getScore())).append('\n');
        sb.append("Overall constraint matches: ")
                .append(renderMatches(solution.getConstraintMatches()))
                .append("\n\n");

        final Map<Long, Talk> occupants = occupantsByTimeslotId(solution);
        sb.append("Timeslots (rooms and times available):\n");
        for (final Timeslot timeslot : nullSafe(solution.getTimeslots())) {
            sb.append(renderTimeslot(timeslot, occupants.get(timeslot.id()))).append('\n');
        }

        sb.append("\nTalks and their assigned timeslot:\n");
        for (final Talk talk : nullSafe(solution.getTalks())) {
            sb.append(renderTalk(talk)).append('\n');
        }

        return sb.toString();
    }

    private static String renderTimeslot(final Timeslot timeslot, final Talk occupant) {
        return "- Timeslot #%d: room '%s', %s-%s, %d seats, beamer=%s, flipchart=%s, %s".formatted(
                timeslot.id(),
                timeslot.room(),
                timeslot.start(),
                timeslot.end(),
                timeslot.seats(),
                timeslot.beamerAvailable(),
                timeslot.flipchartAvailable(),
                occupant == null
                        ? "FREE (no talk assigned)"
                        : "taken by talk #%d '%s'".formatted(occupant.id(), occupant.title()));
    }

    /**
     * Indexes the assigned talks by timeslot id so every timeslot can be labelled free or taken.
     * Without it the model would have to invert the talk-to-timeslot mapping itself to see what is
     * still available, which it does unreliably - and "was a suitable slot free?" is exactly the
     * question behind most "why is this talk here / not scheduled?" questions.
     * <p>
     * A timeslot can legitimately hold more than one talk: double-booking is a hard violation, not an
     * impossibility, so the first occupant wins and the double booking itself is visible in the
     * constraint matches.
     */
    private static Map<Long, Talk> occupantsByTimeslotId(final PlanningSolution solution) {
        final Map<Long, Talk> occupants = new HashMap<>();
        for (final Talk talk : nullSafe(solution.getTalks())) {
            if (talk.timeslot() != null) {
                occupants.putIfAbsent(talk.timeslot().id(), talk);
            }
        }
        return occupants;
    }

    private static String renderTalk(final Talk talk) {
        final Timeslot timeslot = talk.timeslot();
        final String assignment = timeslot == null
                ? "UNASSIGNED"
                : "timeslot #%d (room '%s', %s-%s, %d seats)".formatted(
                timeslot.id(), timeslot.room(), timeslot.start(), timeslot.end(), timeslot.seats());
        return ("- Talk #%d '%s' by %s: favorites=%d, beamerRequired=%s, flipchartRequired=%s, "
                + "%sassigned to %s; constraint matches: %s").formatted(
                talk.id(),
                talk.title(),
                talk.speaker(),
                talk.favorites(),
                talk.beamerRequired(),
                talk.flipchartRequired(),
                renderPresets(talk),
                assignment,
                renderMatches(talk.constraintMatches()));
    }

    /**
     * Describes the placement a talk asked for, so the model can distinguish an organizer's request
     * from a choice the solver made freely. Empty when the talk requested nothing.
     * <p>
     * Both a start time and a room are rendered, independently: a room-only request is just as real
     * as a time-only one, and omitting it would leave the model unable to explain why a talk was not
     * moved to an otherwise suitable free timeslot.
     * <p>
     * The wording deliberately avoids the word "pinned". A request is enforced by the hard
     * {@code timePresetHonored} constraint, not by making the talk immovable, so the solver may
     * still leave an over-booked talk unscheduled rather than break the request.
     */
    private static String renderPresets(final Talk talk) {
        final boolean hasTime = talk.timePreset() != null;
        final boolean hasRoom = talk.roomPreset() != null;
        if (!hasTime && !hasRoom) {
            return "";
        }
        final String request;
        if (hasTime && hasRoom) {
            request = "start time %s in room '%s'".formatted(talk.timePreset(), talk.roomPreset());
        } else if (hasTime) {
            request = "start time %s (room chosen by the solver)".formatted(talk.timePreset());
        } else {
            request = "room '%s' (start time chosen by the solver)".formatted(talk.roomPreset());
        }
        return "REQUESTED %s, ".formatted(request);
    }

    private static String renderScore(final Score score) {
        if (score == null) {
            return "unknown (not solved)";
        }
        return "%dhard/%dmedium/%dsoft, feasible=%s".formatted(
                score.hardScore(), score.mediumScore(), score.softScore(), score.feasible());
    }

    private static String renderMatches(final List<ConstraintMatch> matches) {
        if (matches == null || matches.isEmpty()) {
            return "none";
        }
        return matches.stream()
                .map(match -> "'%s' (%dhard/%dmedium/%dsoft)".formatted(
                        match.constraintName(), match.hardScore(), match.mediumScore(), match.softScore()))
                .reduce((a, b) -> a + ", " + b)
                .orElse("none");
    }

    private static <T> List<T> nullSafe(final List<T> list) {
        return list == null ? List.of() : list;
    }
}
