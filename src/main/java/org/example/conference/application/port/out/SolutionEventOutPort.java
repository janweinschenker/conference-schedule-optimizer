package org.example.conference.application.port.out;

import org.example.conference.domain.PlanningSolution;

/**
 * Outbound port notified whenever a planning solution has been saved, so interested inbound
 * adapters (currently an in-process Spring event bus feeding SSE) can react to it.
 *
 * <p>This interface is deliberately the single seam between "a solution changed" and "someone is
 * told about it". Today it is backed by an in-process {@code ApplicationEventPublisher}, but the
 * contract is intentionally transport-agnostic: a future implementation could instead react to a
 * database-level change feed (SQL Server Service Broker, or Postgres {@code LISTEN}/{@code NOTIFY})
 * so that solutions written by other application instances also reach every SSE subscriber. Swapping
 * to such a listener would only replace the adapter behind this port &mdash; the SSE side stays
 * untouched.
 */
public interface SolutionEventOutPort {

    /**
     * Announces that the given, already-persisted solution is now the current one.
     *
     * @param solution the saved solution (must have a non-null id)
     */
    void solutionSaved(PlanningSolution solution);
}
