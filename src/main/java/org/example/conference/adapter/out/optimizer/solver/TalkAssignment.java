package org.example.conference.adapter.out.optimizer.solver;

import ai.timefold.solver.core.api.domain.entity.PlanningEntity;
import ai.timefold.solver.core.api.domain.lookup.PlanningId;
import ai.timefold.solver.core.api.domain.variable.PlanningVariable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Timefold planning entity: a talk whose {@link #timeslot} is chosen by the solver.
 * <p>
 * Must be mutable (the solver reassigns {@link #timeslot} while searching), which is why the
 * immutable domain {@code Talk} record cannot be annotated directly and is mapped to this class.
 */
@PlanningEntity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TalkAssignment {

    @PlanningId
    private long id;
    private String title;
    private boolean beamerRequired;
    private boolean flipchartRequired;
    private int favorites;

    @PlanningVariable
    private SolverTimeslot timeslot;
}
