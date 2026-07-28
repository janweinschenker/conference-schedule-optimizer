package org.example.conference.application.usecase;

import lombok.RequiredArgsConstructor;
import org.example.conference.application.port.in.ScenarioUsecaseInPort;
import org.example.conference.application.port.out.OptimizerOutPort;
import org.example.conference.application.port.out.PersistenceOutPort;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.ScenarioResult;
import org.example.conference.domain.Talk;
import org.example.conference.domain.Timeslot;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Answers "what if we move this talk?" questions without persisting anything.
 * <p>
 * The scenario re-uses the ordinary planning flow and the preset-pinning mechanism: the target talk
 * is given a time (and room) preset matching the chosen timeslot so the solver locks it there, then
 * the whole schedule is re-solved and its score compared to the baseline (the current plan).
 */
@Service
@RequiredArgsConstructor
public class ScenarioUsecase implements ScenarioUsecaseInPort {

    private final PersistenceOutPort persistenceOutPort;
    private final OptimizerOutPort optimizerOutPort;

    @Override
    public Optional<ScenarioResult> whatIfMove(final Long planningSolutionId,
                                               final long talkId,
                                               final long timeslotId) {
        return resolveSolution(planningSolutionId)
                .flatMap(solution -> runScenario(solution, talkId, timeslotId));
    }

    private Optional<ScenarioResult> runScenario(final PlanningSolution baseline,
                                                 final long talkId,
                                                 final long timeslotId) {
        final Optional<Talk> target = findTalk(baseline, talkId);
        final Optional<Timeslot> timeslot = findTimeslot(baseline, timeslotId);
        if (target.isEmpty() || timeslot.isEmpty()) {
            return Optional.empty();
        }

        final PlanningSolution scenario = pin(baseline, target.get(), timeslot.get());
        final PlanningSolution solved = optimizerOutPort.optimize(scenario);

        return Optional.of(new ScenarioResult(
                talkId,
                target.get().title(),
                timeslotId,
                baseline.getScore(),
                solved.getScore()));
    }

    /**
     * Returns a copy of the solution in which the target talk is pinned to the given timeslot by
     * setting its time (and room) preset; all other talks keep their existing presets.
     */
    private PlanningSolution pin(final PlanningSolution baseline, final Talk target, final Timeslot timeslot) {
        final List<Talk> talks = baseline.getTalks().stream()
                .map(talk -> talk.id().equals(target.id()) ? withPin(talk, timeslot) : talk)
                .toList();

        final PlanningSolution scenario = new PlanningSolution();
        scenario.setId(baseline.getId());
        scenario.setTimeslots(baseline.getTimeslots());
        scenario.setTalks(talks);
        return scenario;
    }

    private Talk withPin(final Talk talk, final Timeslot timeslot) {
        return new Talk(
                talk.id(), talk.duration(), talk.title(), talk.speaker(),
                talk.beamerRequired(), talk.flipchartRequired(), talk.favorites(),
                timeslot.start(), timeslot.room(),
                talk.planningSolution(), talk.timeslot(),
                talk.created(), talk.updated(), talk.createdBy(), talk.updatedBy(),
                talk.score(), talk.constraintMatches());
    }

    private Optional<Talk> findTalk(final PlanningSolution solution, final long talkId) {
        return solution.getTalks().stream()
                .filter(talk -> talk.id() != null && talk.id() == talkId)
                .findFirst();
    }

    private Optional<Timeslot> findTimeslot(final PlanningSolution solution, final long timeslotId) {
        return solution.getTimeslots().stream()
                .filter(timeslot -> timeslot.id() != null && timeslot.id() == timeslotId)
                .findFirst();
    }

    private Optional<PlanningSolution> resolveSolution(final Long planningSolutionId) {
        return planningSolutionId == null
                ? persistenceOutPort.getLatest()
                : persistenceOutPort.getById(planningSolutionId);
    }
}
