package org.example.conference.application.workflow;

import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.example.conference.application.port.in.ManageTalkPresetInPort;
import org.example.conference.application.port.in.ManageTimeslotPresetInPort;
import org.example.conference.application.port.in.PersistenceInPort;
import org.example.conference.application.port.in.PlanningUsecaseInPort;
import org.example.conference.application.port.out.SolutionEventOutPort;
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
    private final SolutionEventOutPort solutionEventOutPort;


    /**
     * Runs the full planning workflow (optimize + persist) asynchronously,
     * so callers can trigger it and return immediately without waiting for completion.
     *
     * <p>The saved instance returned by {@link PersistenceInPort#save} &mdash; not the pre-save
     * optimizer result, which still has a {@code null} id &mdash; is what gets published, and it is
     * published only after {@code save} returns. Since {@code save} is the transactional boundary and
     * this workflow is not itself transactional, the row is already committed by the time we publish,
     * so subscribers never observe a solution that a rollback could still make disappear.
     */
    @Async
    public void createPlanningSolution() {
        final List<TalkPreset> allTalks = manageTalkPresetInPort.getAll();
        final List<TimeslotPreset> allTimeslots = manageTimeslotPresetInPort.getAll();
        final var result = planningUsecaseInPort.optimize(allTalks, allTimeslots);
        final var saved = persistenceInPort.save(result);
        solutionEventOutPort.solutionSaved(saved);
    }

}
