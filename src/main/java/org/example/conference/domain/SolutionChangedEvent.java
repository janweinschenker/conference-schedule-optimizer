package org.example.conference.domain;

import java.time.Instant;

/**
 * Domain event announcing that a planning solution was (re)computed and persisted.
 *
 * <p>It carries only a flat, already-explained snapshot (id + score facets) rather than the whole
 * {@link PlanningSolution} graph, so it can be pushed verbatim to remote SSE subscribers without
 * leaking the persistence/optimizer model or forcing lazy JPA associations to load outside a
 * transaction. Being an immutable record it is safe to hand to any number of listeners concurrently.
 *
 * @param solutionId the id of the persisted solution (never null once saved)
 * @param hardScore  the hard-constraint score (0 means all hard constraints satisfied)
 * @param mediumScore the medium-constraint score (0 means no schedulable talk was left unscheduled)
 * @param softScore  the soft-constraint score (closer to 0 is better)
 * @param feasible   true if no hard constraint is broken
 * @param occurredAt when the change was published, for client-side ordering/deduplication
 */
public record SolutionChangedEvent(Long solutionId, int hardScore, int mediumScore, int softScore,
                                   boolean feasible, Instant occurredAt) {
}
