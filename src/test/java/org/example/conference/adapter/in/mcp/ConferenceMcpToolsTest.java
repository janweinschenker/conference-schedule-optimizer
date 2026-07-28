package org.example.conference.adapter.in.mcp;

import org.example.conference.adapter.in.mcp.view.ConstraintView;
import org.example.conference.adapter.in.mcp.view.ScenarioView;
import org.example.conference.adapter.in.mcp.view.SolutionView;
import org.example.conference.application.port.in.ExplainUsecaseInPort;
import org.example.conference.application.port.in.PersistenceInPort;
import org.example.conference.application.port.in.ScenarioUsecaseInPort;
import org.example.conference.domain.Explanation;
import org.example.conference.domain.ExplanationQuery;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.ScenarioResult;
import org.example.conference.domain.Score;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConferenceMcpTools")
class ConferenceMcpToolsTest {

    @Mock
    private PersistenceInPort persistenceInPort;

    @Mock
    private ExplainUsecaseInPort explainUsecaseInPort;

    @Mock
    private ScenarioUsecaseInPort scenarioUsecaseInPort;

    @InjectMocks
    private ConferenceMcpTools sut;

    private static PlanningSolution solution(final long id) {
        final PlanningSolution solution = new PlanningSolution();
        solution.setId(id);
        solution.setScore(new Score(0, -10, true));
        return solution;
    }

    @Test
    @DisplayName("getLatestSolution_shouldMapLatestSolutionToView")
    void getLatestSolution_shouldMapLatest() {
        // given
        when(persistenceInPort.getLatest()).thenReturn(Optional.of(solution(7L)));

        // when
        final SolutionView view = sut.getLatestSolution();

        // then
        assertThat(view).isNotNull();
        assertThat(view.id()).isEqualTo(7L);
        assertThat(view.score().softScore()).isEqualTo(-10);
    }

    @Test
    @DisplayName("getLatestSolution_shouldReturnNullWhenNoSolutionExists")
    void getLatestSolution_shouldReturnNullWhenEmpty() {
        // given
        when(persistenceInPort.getLatest()).thenReturn(Optional.empty());

        // when / then
        assertThat(sut.getLatestSolution()).isNull();
    }

    @Test
    @DisplayName("getSolution_shouldMapSolutionByIdToView")
    void getSolution_shouldMapById() {
        // given
        when(persistenceInPort.getById(42L)).thenReturn(Optional.of(solution(42L)));

        // when
        final SolutionView view = sut.getSolution(42L);

        // then
        assertThat(view).isNotNull();
        assertThat(view.id()).isEqualTo(42L);
    }

    @Test
    @DisplayName("listConstraints_shouldReturnFourHardAndOneSoftConstraint")
    void listConstraints_shouldReturnCatalogue() {
        // when
        final List<ConstraintView> constraints = sut.listConstraints();

        // then
        assertThat(constraints).hasSize(5);
        assertThat(constraints).filteredOn(c -> c.type().equals("HARD")).hasSize(4);
        assertThat(constraints).filteredOn(c -> c.type().equals("SOFT")).hasSize(1);
    }

    @Test
    @DisplayName("explainTalkPlacement_shouldReturnAnswerFromExplainUsecase")
    void explainTalkPlacement_shouldReturnAnswer() {
        // given
        final ArgumentCaptor<ExplanationQuery> captor = ArgumentCaptor.forClass(ExplanationQuery.class);
        when(explainUsecaseInPort.explain(captor.capture()))
                .thenReturn(Optional.of(new Explanation("Because it needs a beamer.", "gpt", 1L, "c1")));

        // when
        final String answer = sut.explainTalkPlacement(3L);

        // then
        assertThat(answer).isEqualTo("Because it needs a beamer.");
        assertThat(captor.getValue().question()).contains("#3");
        assertThat(captor.getValue().planningSolutionId()).isNull();
    }

    @Test
    @DisplayName("explainTalkPlacement_shouldReturnMessageWhenNoSolution")
    void explainTalkPlacement_shouldReturnMessageWhenEmpty() {
        // given
        when(explainUsecaseInPort.explain(org.mockito.ArgumentMatchers.any())).thenReturn(Optional.empty());

        // when
        final String answer = sut.explainTalkPlacement(3L);

        // then
        assertThat(answer).isEqualTo("No planning solution is available yet.");
    }

    @Test
    @DisplayName("whatIfMove_shouldMapScenarioResultToView")
    void whatIfMove_shouldMapScenario() {
        // given
        final ScenarioResult result =
                new ScenarioResult(3L, "Talk 3", 2L, new Score(0, -60, true), new Score(0, -20, true));
        when(scenarioUsecaseInPort.whatIfMove(null, 3L, 2L)).thenReturn(Optional.of(result));

        // when
        final ScenarioView view = sut.whatIfMove(3L, 2L);

        // then
        assertThat(view).isNotNull();
        assertThat(view.talkId()).isEqualTo(3L);
        assertThat(view.softDelta()).isEqualTo(40);
        assertThat(view.improved()).isTrue();
    }

    @Test
    @DisplayName("whatIfMove_shouldReturnNullWhenScenarioNotPossible")
    void whatIfMove_shouldReturnNullWhenEmpty() {
        // given
        when(scenarioUsecaseInPort.whatIfMove(null, 3L, 99L)).thenReturn(Optional.empty());

        // when / then
        assertThat(sut.whatIfMove(3L, 99L)).isNull();
    }
}
