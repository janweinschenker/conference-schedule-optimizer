package org.example.conference.application.port.out;

import org.example.conference.domain.Explanation;
import org.example.conference.domain.PlanningSolution;

public interface ExplainerOutPort {

    /**
     * Asks the GenAI model a question about a planning solution. The solver constraints and the
     * solution (including its score and constraint matches) are supplied as context; the
     * conversation id ties together the turns of a multi-turn conversation.
     *
     * @param question       the natural-language question
     * @param conversationId id correlating the turns of a conversation
     * @param solution       the planning solution to explain
     * @return the generated answer
     */
    Explanation explain(String question, String conversationId, PlanningSolution solution);
}
