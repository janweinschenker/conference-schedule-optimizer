package org.example.conference.application.workflow;

import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.example.conference.application.port.in.ManageTalkPresetInPort;
import org.example.conference.application.port.in.ManageTimeslotPresetInPort;
import org.example.conference.application.port.in.PersistenceInPort;
import org.example.conference.application.port.in.PlanningUsecaseInPort;
import org.example.conference.application.port.out.SolutionEventOutPort;
import org.example.conference.domain.PlanningSolution;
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
     * Runs the full planning workflow (optimize the presets + persist) asynchronously, so callers
     * can trigger it and return immediately without waiting for completion.
     */
    @Async
    public void createPlanningSolution() {
        final List<TalkPreset> allTalks = manageTalkPresetInPort.getAll();
        final List<TimeslotPreset> allTimeslots = manageTimeslotPresetInPort.getAll();
        final var result = planningUsecaseInPort.optimize(allTalks, allTimeslots);
        saveAndPublish(result);
    }

    /**
     * Re-plans the CURRENT schedule synchronously and returns the saved result.
     * <p>
     * Deliberately not {@code @Async}: an MCP tool call must return the fresh plan, and the solver
     * self-terminates after {@code ConferenceSolverConfig.SOLVE_LIMIT} (5s), so blocking is fine.
     * <p>
     * When a plan exists it is re-solved via the single-argument {@code optimize} overload, so the
     * pins the user just made are carried into the new solution &mdash; unlike the REST
     * {@code createPlanningSolution} flow, which rebuilds from the preset master data and would
     * discard them. With an empty database it falls back to that preset flow so the tool still
     * produces a plan.
     */
    public PlanningSolution replanCurrentSolution() {
        final var result = persistenceInPort.getLatest()
                .map(planningUsecaseInPort::optimize)
                .orElseGet(() -> planningUsecaseInPort.optimize(
                        manageTalkPresetInPort.getAll(), manageTimeslotPresetInPort.getAll()));
        return saveAndPublish(result);
    }

    /**
     * Persists the optimizer result and publishes the SAVED instance &mdash; not the pre-save
     * result, which still has a {@code null} id &mdash; and only after {@code save} returns. Since
     * {@code save} is the transactional boundary and this workflow is not itself transactional, the
     * row is already committed by the time we publish, so subscribers never observe a solution that a
     * rollback could still make disappear.
     */
    private PlanningSolution saveAndPublish(final PlanningSolution result) {
        final var saved = persistenceInPort.save(result);
        solutionEventOutPort.solutionSaved(saved);
        return saved;
    }

}
