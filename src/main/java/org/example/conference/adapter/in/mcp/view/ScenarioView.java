package org.example.conference.adapter.in.mcp.view;

/**
 * The MCP view of a {@code whatIfMove} scenario outcome, with explicit score deltas so the agent
 * can immediately tell whether the move helps.
 *
 * @param talkId           the talk that was moved
 * @param talkTitle        the talk's title
 * @param targetTimeslotId the timeslot the talk was pinned to
 * @param baseline         the score of the current plan before the move
 * @param scenario         the score after pinning the talk and re-solving
 * @param hardDelta        scenario minus baseline hard score (positive means fewer hard violations)
 * @param mediumDelta      scenario minus baseline medium score (positive means fewer unscheduled talks)
 * @param softDelta        scenario minus baseline soft score (positive means a better soft score)
 * @param improved         whether the scenario score outranks the baseline lexicographically (hard
 *                         before medium before soft), the same way the solver ranks solutions
 */
public record ScenarioView(
        long talkId,
        String talkTitle,
        long targetTimeslotId,
        SolutionView.ScoreView baseline,
        SolutionView.ScoreView scenario,
        int hardDelta,
        int mediumDelta,
        int softDelta,
        boolean improved) {
}
