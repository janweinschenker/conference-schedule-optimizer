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
     * @return medium-score change (scenario minus baseline); positive means fewer unscheduled talks
     */
    public int mediumDelta() {
        return scenario.mediumScore() - baseline.mediumScore();
    }

    /**
     * @return soft-score change (scenario minus baseline); positive means a better soft score
     */
    public int softDelta() {
        return scenario.softScore() - baseline.softScore();
    }

    /**
     * Judges the scenario the same way the solver itself ranks solutions: <em>lexicographically</em>,
     * hard before medium before soft. The first level that differs decides, so trading any amount of
     * soft score for a single hard point is an improvement, and losing a hard point is never
     * redeemed by a soft gain.
     * <p>
     * A Pareto rule ("better on one level, worse on none") would be wrong here: it would report a
     * move that removes a hard conflict at some soft cost as "not an improvement", even though
     * Timefold would strictly prefer it.
     *
     * @return {@code true} if the scenario score outranks the baseline score
     */
    public boolean improved() {
        if (hardDelta() != 0) {
            return hardDelta() > 0;
        }
        if (mediumDelta() != 0) {
            return mediumDelta() > 0;
        }
        return softDelta() > 0;
    }
}
