package org.example.conference.adapter.out.explainer;

import org.example.conference.domain.ConstraintMatch;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Score;
import org.example.conference.domain.Talk;
import org.example.conference.domain.Timeslot;

import java.util.List;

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

        sb.append("Timeslots (rooms and times available):\n");
        for (final Timeslot timeslot : nullSafe(solution.getTimeslots())) {
            sb.append(renderTimeslot(timeslot)).append('\n');
        }

        sb.append("\nTalks and their assigned timeslot:\n");
        for (final Talk talk : nullSafe(solution.getTalks())) {
            sb.append(renderTalk(talk)).append('\n');
        }

        return sb.toString();
    }

    private static String renderTimeslot(final Timeslot timeslot) {
        return "- Timeslot #%d: room '%s', %s-%s, %d seats, beamer=%s, flipchart=%s".formatted(
                timeslot.id(),
                timeslot.room(),
                timeslot.start(),
                timeslot.end(),
                timeslot.seats(),
                timeslot.beamerAvailable(),
                timeslot.flipchartAvailable());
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
                renderPin(talk),
                assignment,
                renderMatches(talk.constraintMatches()));
    }

    /**
     * Describes an explicit pin so the model can explain that a placement was fixed by the user
     * rather than chosen by the solver. Empty when the talk carries no time preset.
     */
    private static String renderPin(final Talk talk) {
        if (talk.timePreset() == null) {
            return "";
        }
        final String room = talk.roomPreset() == null ? "any room" : "room '" + talk.roomPreset() + "'";
        return "PINNED to %s in %s (solver forbidden to move it), ".formatted(talk.timePreset(), room);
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
