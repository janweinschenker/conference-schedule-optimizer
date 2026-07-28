package org.example.conference.adapter.in.restexplain;

import org.example.conference.api.model.ExplanationRequest;
import org.example.conference.api.model.ExplanationViewModel;
import org.example.conference.application.port.in.ExplainUsecaseInPort;
import org.example.conference.domain.Explanation;
import org.example.conference.domain.ExplanationQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ExplainRestInAdapter")
class ExplainRestInAdapterTest {

    @Mock
    private ExplainUsecaseInPort explainUsecase;

    @InjectMocks
    private ExplainRestInAdapter sut;

    @Test
    @DisplayName("explainPlanningSolution_shouldReturn200WithAnswerAndPassQuery")
    void explainPlanningSolution_shouldReturn200WithAnswerAndPassQuery() {
        // given
        final ExplanationRequest request = new ExplanationRequest("Why Room 4?")
                .planningSolutionId(99L)
                .conversationId("conv-1");
        final Explanation explanation = new Explanation("Because it fits.", "gpt-4.1-mini", 99L, "conv-1");
        when(explainUsecase.explain(org.mockito.ArgumentMatchers.any())).thenReturn(Optional.of(explanation));

        // when
        final ResponseEntity<ExplanationViewModel> response = sut.explainPlanningSolution(request);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getAnswer()).isEqualTo("Because it fits.");
        assertThat(response.getBody().getModel()).isEqualTo("gpt-4.1-mini");
        assertThat(response.getBody().getPlanningSolutionId()).isEqualTo(99L);
        assertThat(response.getBody().getConversationId()).isEqualTo("conv-1");

        final ArgumentCaptor<ExplanationQuery> captor = ArgumentCaptor.forClass(ExplanationQuery.class);
        org.mockito.Mockito.verify(explainUsecase).explain(captor.capture());
        assertThat(captor.getValue().question()).isEqualTo("Why Room 4?");
        assertThat(captor.getValue().planningSolutionId()).isEqualTo(99L);
        assertThat(captor.getValue().conversationId()).isEqualTo("conv-1");
    }

    @Test
    @DisplayName("explainPlanningSolution_shouldReturn404WhenNoSolutionExists")
    void explainPlanningSolution_shouldReturn404WhenNoSolutionExists() {
        // given
        final ExplanationRequest request = new ExplanationRequest("Why Room 4?");
        when(explainUsecase.explain(org.mockito.ArgumentMatchers.any())).thenReturn(Optional.empty());

        // when
        final ResponseEntity<ExplanationViewModel> response = sut.explainPlanningSolution(request);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNull();
    }
}
