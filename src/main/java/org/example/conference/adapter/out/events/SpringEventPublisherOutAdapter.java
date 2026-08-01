package org.example.conference.adapter.out.events;

import lombok.RequiredArgsConstructor;
import org.example.conference.application.port.out.SolutionEventOutPort;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Score;
import org.example.conference.domain.SolutionChangedEvent;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Outbound adapter that turns a saved {@link PlanningSolution} into a flat
 * {@link SolutionChangedEvent} and hands it to Spring's in-process {@link ApplicationEventPublisher}.
 *
 * <p>The domain&mdash;to&mdash;event mapping lives here (in the adapter) rather than in the
 * application core, keeping the core ignorant of the transport. Using the in-process event bus keeps
 * publisher and SSE subscriber fully decoupled while both run in the same JVM; this class is the one
 * that a database-level change feed would replace should multi-instance fan-out ever be needed
 * (see {@link SolutionEventOutPort}).
 */
@Service
@RequiredArgsConstructor
@NullMarked
public class SpringEventPublisherOutAdapter implements SolutionEventOutPort {

    private final ApplicationEventPublisher applicationEventPublisher;

    @Override
    public void solutionSaved(final PlanningSolution solution) {
        applicationEventPublisher.publishEvent(toEvent(solution));
    }

    /**
     * Maps to a change event, tolerating a still-unscored solution: a {@code null} {@link Score}
     * degrades to 0/0/infeasible rather than failing, so a solution can always be announced.
     */
    private SolutionChangedEvent toEvent(final PlanningSolution solution) {
        final Score score = solution.getScore();
        final int hardScore = score != null ? score.hardScore() : 0;
        final int mediumScore = score != null ? score.mediumScore() : 0;
        final int softScore = score != null ? score.softScore() : 0;
        final boolean feasible = score != null && score.feasible();
        return new SolutionChangedEvent(solution.getId(), hardScore, mediumScore, softScore,
                feasible, Instant.now());
    }
}
