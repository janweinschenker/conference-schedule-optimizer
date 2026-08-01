package org.example.conference.adapter.out.optimizer.solver;

import ai.timefold.solver.core.api.domain.solution.PlanningEntityCollectionProperty;
import ai.timefold.solver.core.api.domain.solution.PlanningScore;
import ai.timefold.solver.core.api.domain.solution.PlanningSolution;
import ai.timefold.solver.core.api.domain.solution.ProblemFactCollectionProperty;
import ai.timefold.solver.core.api.domain.valuerange.ValueRangeProvider;
import ai.timefold.solver.core.api.score.buildin.hardmediumsoft.HardMediumSoftScore;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Timefold planning solution holding the planning entities ({@link TalkAssignment}),
 * the value range ({@link SolverTimeslot}) and the resulting {@link HardMediumSoftScore}.
 */
@PlanningSolution
@Getter
@Setter
@NoArgsConstructor
public class ConferenceSolution {

    @PlanningEntityCollectionProperty
    private List<TalkAssignment> talks;

    @ValueRangeProvider
    @ProblemFactCollectionProperty
    private List<SolverTimeslot> timeslots;

    @PlanningScore
    private HardMediumSoftScore score;

    public ConferenceSolution(final List<TalkAssignment> talks, final List<SolverTimeslot> timeslots) {
        this.talks = talks;
        this.timeslots = timeslots;
    }
}
