package org.example.conference.application.workflow;

import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.example.conference.application.port.in.ManageTalkPresetInPort;
import org.example.conference.application.port.in.ManageTimeslotPresetInPort;
import org.example.conference.application.port.in.PersistenceInPort;
import org.example.conference.application.port.in.PlanningUsecaseInPort;
import org.example.conference.domain.TalkPreset;
import org.example.conference.domain.TimeslotPreset;
import org.jspecify.annotations.NullMarked;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Setter
@Slf4j
@NullMarked
public class PlanningSolutionWorkflow {

    private final ManageTalkPresetInPort manageTalkPresetInPort;
    private final ManageTimeslotPresetInPort manageTimeslotPresetInPort;
    private final PlanningUsecaseInPort planningUsecaseInPort;
    private final PersistenceInPort persistenceInPort;


    /**
     * Runs the full planning workflow (optimize + persist) asynchronously,
     * so callers can trigger it and return immediately without waiting for completion.
     */
    @Async
    public void createPlanningSolution() {
        final List<TalkPreset> allTalks = manageTalkPresetInPort.getAll();
        final List<TimeslotPreset> allTimeslots = manageTimeslotPresetInPort.getAll();
        final var result = planningUsecaseInPort.optimize(allTalks, allTimeslots);
        persistenceInPort.save(result);
    }

}
