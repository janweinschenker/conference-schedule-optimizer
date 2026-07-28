package org.example.conference.application.usecase;

import lombok.RequiredArgsConstructor;
import org.example.conference.application.port.in.ExplainUsecaseInPort;
import org.example.conference.application.port.out.ExplainerOutPort;
import org.example.conference.application.port.out.PersistenceOutPort;
import org.example.conference.domain.Explanation;
import org.example.conference.domain.ExplanationQuery;
import org.example.conference.domain.PlanningSolution;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ExplainUsecase implements ExplainUsecaseInPort {

    private final PersistenceOutPort persistenceOutPort;
    private final ExplainerOutPort explainerOutPort;

    @Override
    public Optional<Explanation> explain(final ExplanationQuery query) {
        return resolveSolution(query.planningSolutionId())
                .map(solution -> explainerOutPort.explain(
                        query.question(), query.conversationId(), solution));
    }

    private Optional<PlanningSolution> resolveSolution(final Long planningSolutionId) {
        return planningSolutionId == null
                ? persistenceOutPort.getLatest()
                : persistenceOutPort.getById(planningSolutionId);
    }
}
