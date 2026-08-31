package org.example.conference.application.port.out;

import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.TalkPreset;
import org.example.conference.domain.TimeslotPreset;

import java.util.List;

public interface OptimizerOutPort {

    PlanningSolution optimize(List<TalkPreset> talkPresets, List<TimeslotPreset> timeslotPresets);

    /**
     * Assigns a matching {@link org.example.conference.domain.Timeslot} to every
     * {@link org.example.conference.domain.Talk} of the given solution.
     *
     * @param unsolved the planning solution containing the talks to plan and the available timeslots
     * @return a new planning solution with an optimized talk-to-timeslot assignment
     */
    PlanningSolution optimize(PlanningSolution unsolved);

    /**
     * Recomputes the score of an <em>already-assigned</em> plan without running the solver: every
     * talk stays in exactly the timeslot it was saved in and the fresh score of that plan as-it-stands
     * is reported.
     * <p>
     * This is deliberately not {@link #optimize(PlanningSolution)}: optimizing would move talks around
     * to improve the score (e.g. relocate an over-capacity talk into a bigger room and report the plan
     * feasible), which would hide the very violation a re-score must expose. After a manual pin the
     * saved plan can be infeasible, so its score must be recalculated in place rather than solved away.
     *
     * @param assigned the planning solution whose talks already carry their assigned timeslots
     * @return a new planning solution with the recomputed score, per-talk scores and constraint
     * matches, and every talk left in its original timeslot
     */
    PlanningSolution score(PlanningSolution assigned);
}
