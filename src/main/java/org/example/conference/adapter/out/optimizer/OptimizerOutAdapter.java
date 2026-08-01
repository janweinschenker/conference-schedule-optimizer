package org.example.conference.adapter.out.optimizer;

import ai.timefold.solver.core.api.score.ScoreExplanation;
import ai.timefold.solver.core.api.score.buildin.hardmediumsoft.HardMediumSoftScore;
import ai.timefold.solver.core.api.solver.SolutionManager;
import ai.timefold.solver.core.api.solver.Solver;
import ai.timefold.solver.core.api.solver.SolverFactory;
import lombok.extern.slf4j.Slf4j;
import org.example.conference.adapter.out.optimizer.mapper.ConferenceSolutionMapper;
import org.example.conference.adapter.out.optimizer.mapper.PresetMapper;
import org.example.conference.adapter.out.optimizer.solver.ConferenceSolution;
import org.example.conference.adapter.out.optimizer.solver.ConferenceSolverConfig;
import org.example.conference.application.port.out.OptimizerOutPort;
import org.example.conference.domain.*;
import org.jspecify.annotations.NullMarked;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
@NullMarked
public class OptimizerOutAdapter implements OptimizerOutPort {

    private final SolverFactory<ConferenceSolution> solverFactory;
    private final SolutionManager<ConferenceSolution, HardMediumSoftScore> solutionManager;

    public OptimizerOutAdapter() {
        this.solverFactory = SolverFactory.create(ConferenceSolverConfig.create());
        this.solutionManager = SolutionManager.create(solverFactory);
    }

    @Override
    public PlanningSolution optimize(final List<TalkPreset> talkPresets, final List<TimeslotPreset> timeslotPresets) {

        log.info("Optimizing presets ...");
        final List<Talk> talks = talkPresets.stream()
                .map(PresetMapper.INSTANCE::toTalk)
                .toList();
        final List<Timeslot> timeslots = timeslotPresets.stream()
                .map(PresetMapper.INSTANCE::toTimeslot)
                .toList();

        final PlanningSolution unsolved = new PlanningSolution();
        unsolved.setTalks(talks);
        unsolved.setTimeslots(timeslots);

        final var optimized = optimize(unsolved);

        log.info("Optimized presets ...");
        return optimized;
    }


    @Override
    public PlanningSolution optimize(final PlanningSolution unsolved) {
        final ConferenceSolution problem = ConferenceSolutionMapper.toSolver(unsolved);

        final Solver<ConferenceSolution> solver = solverFactory.buildSolver();
        final ConferenceSolution solved = solver.solve(problem);

        final ScoreExplanation<ConferenceSolution, HardMediumSoftScore> explanation = solutionManager.explain(solved);
        log.info("Solved conference schedule with score {}", explanation.getScore());

        return ConferenceSolutionMapper.toDomain(solved, unsolved, explanation);
    }
}
