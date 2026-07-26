package org.example.conference.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

/**
 * A conference planning solution.
 * <ul>
 *     <li>{@code id} - the unique identifier of the planning solution</li>
 *     <li>{@code timeslots} - the available timeslots (rooms + time intervals)</li>
 *     <li>{@code talks} - the talks, each with its assigned timeslot after solving</li>
 *     <li>{@code score} - the overall score of the solution, or {@code null} if not yet solved</li>
 *     <li>{@code constraintMatches} - the per-constraint score totals, explaining the overall result</li>
 * </ul>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PlanningSolution {
    private Long id;
    private List<Timeslot> timeslots;
    private List<Talk> talks;
    private Instant created;
    private Instant updated;
    private String createdBy;
    private String updatedBy;
    private Score score;
    private List<ConstraintMatch> constraintMatches;
}
