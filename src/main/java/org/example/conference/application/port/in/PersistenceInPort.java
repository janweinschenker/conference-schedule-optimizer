package org.example.conference.application.port.in;

import org.example.conference.domain.PlanningSolution;

import java.util.Optional;

public interface PersistenceInPort {

    /**
     * @return the most recently created planning solution, or empty if none exists
     */
    Optional<PlanningSolution> getLatest();

    /**
     * @param id the planning solution id
     * @return the planning solution with the given id, or empty if none exists
     */
    Optional<PlanningSolution> getById(Long id);

    PlanningSolution save(PlanningSolution planningSolution);
}
