package org.example.conference.application.port.in;

import org.example.conference.domain.Explanation;
import org.example.conference.domain.ExplanationQuery;

import java.util.Optional;

public interface ExplainUsecaseInPort {

    /**
     * Answers a natural-language question about a planning solution.
     *
     * @param query the question, the target planning solution and the (optional) conversation id
     * @return the generated answer together with the conversation id for follow-up questions, or
     * empty if no matching planning solution exists
     */
    Optional<Explanation> explain(ExplanationQuery query);
}
