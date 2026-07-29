package org.example.conference.adapter.out.optimizer.solver;

import ai.timefold.solver.core.config.solver.SolverConfig;
import ai.timefold.solver.core.config.solver.termination.TerminationConfig;
import org.jspecify.annotations.NullMarked;

import java.time.Duration;

/**
 * Single definition of the Timefold solver setup.
 *
 * <p>Shared by every component that needs the solver, so the solution/entity/constraint wiring
 * exists exactly once: the solving adapter uses it to run the optimization, the constraint
 * catalogue adapter uses it to introspect the constraint meta model.
 */
@NullMarked
public final class ConferenceSolverConfig {

    /** How long the solver is allowed to search before returning its best solution. */
    public static final Duration SOLVE_LIMIT = Duration.ofSeconds(5);

    private ConferenceSolverConfig() {
    }

    public static SolverConfig create() {
        return new SolverConfig()
                .withSolutionClass(ConferenceSolution.class)
                .withEntityClasses(TalkAssignment.class)
                .withConstraintProviderClass(ConferenceConstraintProvider.class)
                .withTerminationConfig(new TerminationConfig()
                        .withSpentLimit(SOLVE_LIMIT));
    }
}
