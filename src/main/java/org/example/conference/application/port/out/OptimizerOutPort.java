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
}
