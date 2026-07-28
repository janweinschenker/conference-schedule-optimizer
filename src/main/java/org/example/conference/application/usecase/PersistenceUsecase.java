package org.example.conference.application.usecase;

import lombok.RequiredArgsConstructor;
import org.example.conference.application.port.in.PersistenceInPort;
import org.example.conference.application.port.out.PersistenceOutPort;
import org.example.conference.domain.PlanningSolution;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PersistenceUsecase implements PersistenceInPort {

    private final PersistenceOutPort persistenceOutPort;

    @Override
    public Optional<PlanningSolution> getLatest() {
        return persistenceOutPort.getLatest();
    }

    @Override
    public Optional<PlanningSolution> getById(final Long id) {
        return persistenceOutPort.getById(id);
    }

    @Override
    public PlanningSolution save(PlanningSolution planningSolution) {
        return persistenceOutPort.save(planningSolution);
    }
}
