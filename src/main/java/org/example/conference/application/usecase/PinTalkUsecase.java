package org.example.conference.application.usecase;

import lombok.RequiredArgsConstructor;
import org.example.conference.application.port.in.PinTalkUsecaseInPort;
import org.example.conference.application.port.out.OptimizerOutPort;
import org.example.conference.application.port.out.PersistenceOutPort;
import org.example.conference.application.port.out.SolutionEventOutPort;
import org.example.conference.domain.PinResult;
import org.example.conference.domain.PlanningSolution;
import org.jspecify.annotations.NullMarked;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pins and unpins a talk in the persisted schedule, then re-scores that schedule in place.
 * <p>
 * A pin is written by the persistence out-port <em>without</em> re-scoring, so the score the saved
 * plan still carries is stale &mdash; a pin can, for instance, place an over-subscribed talk into a
 * room that is too small and thereby break a HARD constraint, yet the plan would keep reporting
 * {@code feasible = true}. This use case closes that gap by orchestrating, strictly in order:
 * <ol>
 *     <li>pin/unpin the talk (persistence),</li>
 *     <li>recompute the real score of the resulting assignment via the optimizer's
 *     {@link OptimizerOutPort#score} &mdash; a pure re-score that never moves a talk, so an
 *     infeasible pin stays infeasible instead of being solved away,</li>
 *     <li>persist that fresh score onto the existing aggregate (persistence),</li>
 *     <li>publish the saved solution so the browser reflects the truthful score at once.</li>
 * </ol>
 * {@link #pin} and {@link #unpin} are {@link Transactional}, so the pin/unpin write and the score
 * update share one transaction (the out-port's own {@code @Transactional} methods join it under the
 * default {@code REQUIRED} propagation). They therefore commit or roll back together: a failure at
 * the re-score or score-persist step rolls the pin back as well, so the database can never be left
 * holding a committed pin with its stale {@code feasible = true} score &mdash; the exact dishonest
 * state this feature exists to eliminate. When the out-port instead <em>returns</em> a failure
 * {@code PinResult}, the schedule was never touched, so nothing is scored, persisted or published.
 * <p>
 * One caveat remains: the {@code solutionSaved} event is published inside the transaction, so if the
 * final commit itself fails the event may already have been emitted for a change that then rolled
 * back. That narrow window is accepted here rather than deferring publication to after commit.
 * <p>
 * The optimizer is orchestrated here, from the application layer, rather than being called from
 * inside the persistence adapter: an {@code adapter} calling another {@code adapter} would violate
 * the hexagonal rule that {@code application} depends on out-ports while adapters do not depend on
 * each other.
 */
@Service
@RequiredArgsConstructor
@NullMarked
public class PinTalkUsecase implements PinTalkUsecaseInPort {

    private final PersistenceOutPort persistenceOutPort;
    private final OptimizerOutPort optimizerOutPort;
    private final SolutionEventOutPort solutionEventOutPort;

    @Override
    @Transactional
    public PinResult pin(final long talkId, final long timeslotId) {
        return rescoreAndPublish(persistenceOutPort.pinTalk(talkId, timeslotId));
    }

    @Override
    @Transactional
    public PinResult unpin(final long talkId) {
        return rescoreAndPublish(persistenceOutPort.unpinTalk(talkId));
    }

    /**
     * Completes a successful pin/unpin by re-scoring the plan, persisting the fresh score and
     * publishing the saved solution &mdash; in that order. A failed {@code pinResult} is returned
     * verbatim so the caller learns the specific reason, and nothing further happens.
     * <p>
     * An empty {@link PersistenceOutPort#updateScore} result is treated as a hard anomaly, not a
     * success: the solution was loaded moments earlier inside this same transaction, so its absence
     * means the row was deleted concurrently. Throwing rolls the pin back with it &mdash; the correct
     * outcome &mdash; instead of returning {@code pinResult}, whose solution still carries the
     * pre-re-score (stale) score the caller must never be handed as a success.
     */
    private PinResult rescoreAndPublish(final PinResult pinResult) {
        if (!pinResult.isSuccess()) {
            return pinResult;
        }
        final PlanningSolution rescored = optimizerOutPort.score(pinResult.solution());
        final PlanningSolution updated = persistenceOutPort.updateScore(rescored)
                .orElseThrow(() -> new IllegalStateException(
                        "Planning solution " + rescored.getId()
                                + " vanished before its re-scored value could be persisted"));
        return publish(updated);
    }

    private PinResult publish(final PlanningSolution updated) {
        solutionEventOutPort.solutionSaved(updated);
        return PinResult.success(updated);
    }
}
