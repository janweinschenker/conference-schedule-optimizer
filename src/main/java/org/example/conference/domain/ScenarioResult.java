package org.example.conference.domain;

/**
 * The outcome of a hypothetical "what if we move this talk?" scenario.
 * <p>
 * The scenario pins the talk to the target timeslot and re-solves the whole schedule; the resulting
 * score can be compared against the baseline (the current plan) to judge whether the move helps.
 *
 * @param talkId           the talk that was moved
 * @param talkTitle        the talk's title (for human-readable answers)
 * @param targetTimeslotId the timeslot the talk was pinned to
 * @param baseline         the score of the current plan before the move
 * @param scenario         the score after pinning the talk and re-solving
 */
public record ScenarioResult(
        long talkId,
        String talkTitle,
        long targetTimeslotId,
        Score baseline,
        Score scenario) {

    /**
     * @return hard-score change (scenario minus baseline); positive means fewer hard violations
     */
    public int hardDelta() {
        return scenario.hardScore() - baseline.hardScore();
    }

    /**
     * @return soft-score change (scenario minus baseline); positive means a better soft score
     */
    public int softDelta() {
        return scenario.softScore() - baseline.softScore();
    }

    /**
     * @return {@code true} if the scenario is at least as good as the baseline on both score levels
     */
    public boolean improved() {
        return hardDelta() >= 0 && softDelta() >= 0 && (hardDelta() > 0 || softDelta() > 0);
    }
}
