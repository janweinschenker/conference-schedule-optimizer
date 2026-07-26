package org.example.conference.domain;

import java.time.Instant;
import java.util.List;

/**
 * @param id                the unique identifier of the planning solution
 * @param timeslots         the available timeslots (rooms + time intervals)
 * @param talks             the talks, each with its assigned timeslot after solving
 * @param score             the overall score of the solution, or {@code null} if not yet solved
 * @param constraintMatches the per-constraint score totals, explaining the overall result
 */
public record PlanningSolution(
        long id,
        List<Timeslot> timeslots,
        List<Talk> talks,
        Instant created,
        Instant updated,
        String createdBy,
        String updatedBy,
        Score score,
        List<ConstraintMatch> constraintMatches) {
}
