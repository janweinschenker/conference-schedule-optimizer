package org.example.conference.application.usecase;

import org.example.conference.application.port.out.OptimizerOutPort;
import org.example.conference.application.port.out.PersistenceOutPort;
import org.example.conference.application.port.out.SolutionEventOutPort;
import org.example.conference.domain.PinFailureReason;
import org.example.conference.domain.PinResult;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Score;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Specification for the pin/unpin orchestration.
 * <p>
 * The use case no longer returns a bare {@code Optional}: it returns a {@link PinResult} that carries
 * either the updated solution (success) or a {@link PinFailureReason} (failure), so the MCP tool can
 * tell the agent WHICH of the three failure causes occurred instead of the literal string "null".
 * <p>
 * On success the use case must run the full chain in order: pin/unpin (persistence) -&gt; re-score
 * (optimizer, no solve) -&gt; persist the fresh score (persistence) -&gt; publish the saved solution.
 * On failure it must short-circuit: no scoring, no update, and above all NO event (a subscriber must
 * never observe a change that never happened).
 * <p>
 * {@code PinResult} / {@code PinFailureReason} are expected in {@code org.example.conference.domain}:
 * the pin outcome is a framework-free result that crosses both the out-port and in-port boundaries
 * and is consumed by the MCP adapter, so it belongs with the other domain result types
 * ({@code ScenarioResult}, {@code Score}) rather than inside a single port package.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("PinTalkUsecase")
class PinTalkUsecaseTest {

    @Mock
    private PersistenceOutPort persistenceOutPort;

    @Mock
    private OptimizerOutPort optimizerOutPort;

    @Mock
    private SolutionEventOutPort solutionEventOutPort;

    @InjectMocks
    private PinTalkUsecase sut;

    private static PlanningSolution solution(final long id, final Score score) {
        final PlanningSolution solution = new PlanningSolution();
        solution.setId(id);
        solution.setScore(score);
        return solution;
    }

    @Test
    @DisplayName("pin_shouldScorePersistAndPublishInOrderWhenTheOutPortPins")
    void pin_shouldScorePersistAndPublishWhenSuccess() {
        // given: the out-port pins the talk and reports success with the pinned aggregate; the pin
        // itself was written WITHOUT re-scoring, so the score it carries is stale (feasible=true).
        final PlanningSolution pinned = solution(1L, new Score(0, 0, 0, true));
        // the optimizer recomputes the real score of that exact assignment (no solve): the pin turned
        // out to be infeasible (over capacity), which the stale pinned solution was hiding.
        final PlanningSolution rescored = solution(1L, new Score(-1, 0, 0, false));
        // persisting the fresh score updates the existing aggregate in place and returns it.
        final PlanningSolution updated = solution(1L, new Score(-1, 0, 0, false));
        when(persistenceOutPort.pinTalk(5L, 11L)).thenReturn(PinResult.success(pinned));
        when(optimizerOutPort.score(pinned)).thenReturn(rescored);
        when(persistenceOutPort.updateScore(rescored)).thenReturn(Optional.of(updated));

        // when
        final PinResult result = sut.pin(5L, 11L);

        // then the caller gets the truthful, persisted solution
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.solution()).isSameAs(updated);

        // and the whole chain ran strictly in order: pin -> score -> updateScore -> publish. Publishing
        // must happen only AFTER the fresh score has been persisted, or a subscriber would see the lie.
        final InOrder inOrder = inOrder(persistenceOutPort, optimizerOutPort, solutionEventOutPort);
        inOrder.verify(persistenceOutPort).pinTalk(5L, 11L);
        inOrder.verify(optimizerOutPort).score(pinned);
        inOrder.verify(persistenceOutPort).updateScore(rescored);
        inOrder.verify(solutionEventOutPort).solutionSaved(updated);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    @DisplayName("pin_shouldThrowAndNotPublishWhenUpdateScoreFindsNoSolution")
    void pin_shouldThrowWhenUpdateScoreEmpty() {
        // given: the pin succeeds and is re-scored, but persisting the fresh score finds no row - the
        // solution was loaded moments earlier in the SAME transaction, so an empty result means it was
        // deleted concurrently. Reporting success here would hand the caller the pre-re-score (stale)
        // solution, which is exactly the dishonest state this feature exists to prevent.
        final PlanningSolution pinned = solution(1L, new Score(0, 0, 0, true));
        final PlanningSolution rescored = solution(1L, new Score(-1, 0, 0, false));
        when(persistenceOutPort.pinTalk(5L, 11L)).thenReturn(PinResult.success(pinned));
        when(optimizerOutPort.score(pinned)).thenReturn(rescored);
        when(persistenceOutPort.updateScore(rescored)).thenReturn(Optional.empty());

        // when / then: it throws (naming the solution id) so the surrounding transaction rolls the pin
        // back, and no phantom event is published for a change that is being undone.
        assertThatThrownBy(() -> sut.pin(5L, 11L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("1");
        verifyNoInteractions(solutionEventOutPort);
    }

    @ParameterizedTest
    @EnumSource(PinFailureReason.class)
    @DisplayName("pin_shouldPropagateTheReasonAndDoNothingElseWhenTheOutPortFails")
    void pin_shouldPropagateReasonAndSkipEverythingWhenFailure(final PinFailureReason reason) {
        // given the out-port declines the pin, naming the specific cause
        when(persistenceOutPort.pinTalk(5L, 99L)).thenReturn(PinResult.failure(reason));

        // when
        final PinResult result = sut.pin(5L, 99L);

        // then the reason is propagated verbatim...
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.reason()).isEqualTo(reason);
        // ...and nothing was scored, persisted or published: the schedule never changed, so an event
        // would be a phantom update and re-scoring would be wasted work.
        verifyNoInteractions(optimizerOutPort, solutionEventOutPort);
        verify(persistenceOutPort, never()).updateScore(org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("unpin_shouldScorePersistAndPublishInOrderWhenTheOutPortUnpins")
    void unpin_shouldScorePersistAndPublishWhenSuccess() {
        // given: unpinning clears the talk's timeslot FK and BOTH presets (time + room), then the same
        // re-score -> updateScore -> publish path runs. NB: clearing the room preset also drops a room
        // request that originally came from master data - that is the accepted, documented semantic.
        final PlanningSolution unpinned = solution(1L, new Score(0, 0, 0, true));
        final PlanningSolution rescored = solution(1L, new Score(0, -20, 0, true));
        final PlanningSolution updated = solution(1L, new Score(0, -20, 0, true));
        when(persistenceOutPort.unpinTalk(5L)).thenReturn(PinResult.success(unpinned));
        when(optimizerOutPort.score(unpinned)).thenReturn(rescored);
        when(persistenceOutPort.updateScore(rescored)).thenReturn(Optional.of(updated));

        // when
        final PinResult result = sut.unpin(5L);

        // then
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.solution()).isSameAs(updated);

        final InOrder inOrder = inOrder(persistenceOutPort, optimizerOutPort, solutionEventOutPort);
        inOrder.verify(persistenceOutPort).unpinTalk(5L);
        inOrder.verify(optimizerOutPort).score(unpinned);
        inOrder.verify(persistenceOutPort).updateScore(rescored);
        inOrder.verify(solutionEventOutPort).solutionSaved(updated);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    @DisplayName("unpin_shouldPropagateTalkNotFoundAndDoNothingElseWhenTheTalkIsMissing")
    void unpin_shouldPropagateTalkNotFoundWhenTalkMissing() {
        // given: the only failure cause for unpin is an unknown talk
        when(persistenceOutPort.unpinTalk(99L)).thenReturn(PinResult.failure(PinFailureReason.TALK_NOT_FOUND));

        // when
        final PinResult result = sut.unpin(99L);

        // then
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.reason()).isEqualTo(PinFailureReason.TALK_NOT_FOUND);
        verifyNoInteractions(optimizerOutPort, solutionEventOutPort);
        verify(persistenceOutPort, never()).updateScore(org.mockito.ArgumentMatchers.any());
    }
}
