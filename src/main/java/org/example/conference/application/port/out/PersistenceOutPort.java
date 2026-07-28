package org.example.conference.application.port.out;

import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Talk;

import java.util.List;
import java.util.Optional;

public interface PersistenceOutPort {

    List<Talk> getAllByPlanningSolution(Long planningSolution);

    /**
     * Persists a finished (solved) planning solution together with its talks, timeslots,
     * score and constraint matches as a new aggregate.
     *
     * @param solution the solved planning solution to persist
     * @return the persisted solution, including generated identifiers
     */
    PlanningSolution save(PlanningSolution solution);

    /**
     * @return the most recently created planning solution, or empty if none has been persisted yet
     */
    Optional<PlanningSolution> getLatest();

    /**
     * @param id the planning solution id
     * @return the planning solution with the given id, or empty if none exists
     */
    Optional<PlanningSolution> getById(Long id);
}
