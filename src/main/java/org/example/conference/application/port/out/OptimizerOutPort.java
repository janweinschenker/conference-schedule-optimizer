package org.example.conference.application.port.out;

import org.example.conference.domain.PlanningSolution;

public interface OptimizerOutPort {

    /**
     * Assigns a matching {@link org.example.conference.domain.Timeslot} to every
     * {@link org.example.conference.domain.Talk} of the given solution.
     *
     * @param unsolved the planning solution containing the talks to plan and the available timeslots
     * @return a new planning solution with an optimized talk-to-timeslot assignment
     */
    PlanningSolution optimize(PlanningSolution unsolved);
}
