package org.example.conference.application.usecase;

import org.example.conference.application.port.out.ExplainerOutPort;
import org.example.conference.application.port.out.PersistenceOutPort;
import org.example.conference.domain.Explanation;
import org.example.conference.domain.ExplanationQuery;
import org.example.conference.domain.PlanningSolution;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ExplainUsecase")
class ExplainUsecaseTest {

    private static final String QUESTION = "Why was talk A planned in Room 4 at 15:00?";
    private static final String CONVERSATION_ID = "conv-1";

    @Mock
    private PersistenceOutPort persistenceOutPort;

    @Mock
    private ExplainerOutPort explainerOutPort;

    @InjectMocks
    private ExplainUsecase sut;

    @Test
    @DisplayName("explain_shouldUseLatestSolutionWhenNoIdGiven")
    void explain_shouldUseLatestSolutionWhenNoIdGiven() {
        // given
        final PlanningSolution solution = new PlanningSolution();
        solution.setId(99L);
        final Explanation explanation = new Explanation("Because …", "gpt-4.1-mini", 99L, CONVERSATION_ID);
        when(persistenceOutPort.getLatest()).thenReturn(Optional.of(solution));
        when(explainerOutPort.explain(QUESTION, CONVERSATION_ID, solution)).thenReturn(explanation);

        // when
        final Optional<Explanation> result =
                sut.explain(new ExplanationQuery(QUESTION, null, CONVERSATION_ID));

        // then
        assertThat(result).contains(explanation);
        verify(persistenceOutPort, never()).getById(ArgumentMatchers.anyLong());
    }

    @Test
    @DisplayName("explain_shouldUseSolutionByIdWhenIdGiven")
    void explain_shouldUseSolutionByIdWhenIdGiven() {
        // given
        final PlanningSolution solution = new PlanningSolution();
        solution.setId(42L);
        final Explanation explanation = new Explanation("Because …", "gpt-4.1-mini", 42L, CONVERSATION_ID);
        when(persistenceOutPort.getById(42L)).thenReturn(Optional.of(solution));
        when(explainerOutPort.explain(QUESTION, CONVERSATION_ID, solution)).thenReturn(explanation);

        // when
        final Optional<Explanation> result =
                sut.explain(new ExplanationQuery(QUESTION, 42L, CONVERSATION_ID));

        // then
        assertThat(result).contains(explanation);
        verify(persistenceOutPort, never()).getLatest();
    }

    @Test
    @DisplayName("explain_shouldReturnEmptyAndNotCallModelWhenSolutionMissing")
    void explain_shouldReturnEmptyAndNotCallModelWhenSolutionMissing() {
        // given
        when(persistenceOutPort.getById(7L)).thenReturn(Optional.empty());

        // when
        final Optional<Explanation> result =
                sut.explain(new ExplanationQuery(QUESTION, 7L, null));

        // then
        assertThat(result).isEmpty();
        verifyNoInteractions(explainerOutPort);
    }
}
