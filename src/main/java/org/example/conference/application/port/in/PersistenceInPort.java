package org.example.conference.application.port.in;

import org.example.conference.domain.PlanningSolution;

import java.util.Optional;

public interface PersistenceInPort {

    /**
     * @return the most recently created planning solution, or empty if none exists
     */
    Optional<PlanningSolution> getLatest();

    PlanningSolution save(PlanningSolution planningSolution);
}
