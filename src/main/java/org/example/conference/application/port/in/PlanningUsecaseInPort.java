package org.example.conference.application.port.in;

import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.TalkPreset;
import org.example.conference.domain.TimeslotPreset;

import java.util.List;

public interface PlanningUsecaseInPort {
    PlanningSolution optimize(PlanningSolution planningSolution);

    PlanningSolution optimize(List<TalkPreset> talkPresets, List<TimeslotPreset> timeslotPresets);
}
