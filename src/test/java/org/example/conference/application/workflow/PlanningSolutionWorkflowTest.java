package org.example.conference.application.workflow;

import org.example.conference.application.port.in.ManageTalkPresetInPort;
import org.example.conference.application.port.in.ManageTimeslotPresetInPort;
import org.example.conference.application.port.in.PersistenceInPort;
import org.example.conference.application.port.in.PlanningUsecaseInPort;
import org.example.conference.application.port.out.SolutionEventOutPort;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Score;
import org.example.conference.domain.TalkPreset;
import org.example.conference.domain.TimeslotPreset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PlanningSolutionWorkflow")
class PlanningSolutionWorkflowTest {

    @Mock
    private ManageTalkPresetInPort manageTalkPresetInPort;

    @Mock
    private ManageTimeslotPresetInPort manageTimeslotPresetInPort;

    @Mock
    private PlanningUsecaseInPort planningUsecaseInPort;

    @Mock
    private PersistenceInPort persistenceInPort;

    @Mock
    private SolutionEventOutPort solutionEventOutPort;

    @InjectMocks
    private PlanningSolutionWorkflow sut;

    @Test
    @DisplayName("createPlanningSolution_shouldOptimizeThePresetsPersistTheResultAndPublishTheSavedSolution")
    void createPlanningSolution_shouldOptimizePersistAndPublish() {
        // given
        final List<TalkPreset> talkPresets = List.of();
        final List<TimeslotPreset> timeslotPresets = List.of();
        final PlanningSolution optimizerResult = new PlanningSolution();
        final PlanningSolution saved = new PlanningSolution();
        saved.setId(42L);
        saved.setScore(new Score(0, 0, -10, true));
        when(manageTalkPresetInPort.getAll()).thenReturn(talkPresets);
        when(manageTimeslotPresetInPort.getAll()).thenReturn(timeslotPresets);
        when(planningUsecaseInPort.optimize(talkPresets, timeslotPresets)).thenReturn(optimizerResult);
        when(persistenceInPort.save(optimizerResult)).thenReturn(saved);

        // when
        sut.createPlanningSolution();

        // then
        verify(planningUsecaseInPort).optimize(talkPresets, timeslotPresets);
        verify(persistenceInPort).save(optimizerResult);
        verify(solutionEventOutPort).solutionSaved(saved);
    }

    @Test
    @DisplayName("createPlanningSolution_shouldPublishTheSavedInstanceAndNotTheOptimizerResultWhichHasNoId")
    void createPlanningSolution_shouldPublishTheSavedInstanceNotTheOptimizerResult() {
        // given
        final PlanningSolution optimizerResult = new PlanningSolution();
        final PlanningSolution saved = new PlanningSolution();
        saved.setId(7L);
        when(manageTalkPresetInPort.getAll()).thenReturn(List.of());
        when(manageTimeslotPresetInPort.getAll()).thenReturn(List.of());
        when(planningUsecaseInPort.optimize(List.of(), List.of())).thenReturn(optimizerResult);
        when(persistenceInPort.save(optimizerResult)).thenReturn(saved);

        // when
        sut.createPlanningSolution();

        // then
        final ArgumentCaptor<PlanningSolution> captor = ArgumentCaptor.forClass(PlanningSolution.class);
        verify(solutionEventOutPort).solutionSaved(captor.capture());
        assertThat(captor.getValue()).isSameAs(saved);
        assertThat(captor.getValue().getId()).isEqualTo(7L);
        assertThat(optimizerResult.getId()).isNull();
    }

    @Test
    @DisplayName("createPlanningSolution_shouldPublishExactlyOnceAndOnlyAfterTheSolutionHasBeenSaved")
    void createPlanningSolution_shouldPublishExactlyOnceAfterSave() {
        // given
        final PlanningSolution optimizerResult = new PlanningSolution();
        final PlanningSolution saved = new PlanningSolution();
        saved.setId(1L);
        when(manageTalkPresetInPort.getAll()).thenReturn(List.of());
        when(manageTimeslotPresetInPort.getAll()).thenReturn(List.of());
        when(planningUsecaseInPort.optimize(List.of(), List.of())).thenReturn(optimizerResult);
        when(persistenceInPort.save(optimizerResult)).thenReturn(saved);

        // when
        sut.createPlanningSolution();

        // then
        final InOrder inOrder = inOrder(persistenceInPort, solutionEventOutPort);
        inOrder.verify(persistenceInPort).save(optimizerResult);
        inOrder.verify(solutionEventOutPort).solutionSaved(saved);
        inOrder.verifyNoMoreInteractions();
    }

    @Test
    @DisplayName("createPlanningSolution_shouldNotPublishWhenSaveFailsSoNoPhantomEventIsEmitted")
    void createPlanningSolution_shouldNotPublishWhenSaveFails() {
        // given
        final PlanningSolution optimizerResult = new PlanningSolution();
        when(manageTalkPresetInPort.getAll()).thenReturn(List.of());
        when(manageTimeslotPresetInPort.getAll()).thenReturn(List.of());
        when(planningUsecaseInPort.optimize(List.of(), List.of())).thenReturn(optimizerResult);
        when(persistenceInPort.save(optimizerResult)).thenThrow(new RuntimeException("db down"));

        // when / then
        assertThatThrownBy(sut::createPlanningSolution)
                .isInstanceOf(RuntimeException.class)
                .hasMessage("db down");
        verifyNoInteractions(solutionEventOutPort);
    }

    @Test
    @DisplayName("createPlanningSolution_shouldNotSaveOrPublishWhenOptimizeFails")
    void createPlanningSolution_shouldNotSaveOrPublishWhenOptimizeFails() {
        // given
        when(manageTalkPresetInPort.getAll()).thenReturn(List.of());
        when(manageTimeslotPresetInPort.getAll()).thenReturn(List.of());
        when(planningUsecaseInPort.optimize(List.of(), List.of()))
                .thenThrow(new RuntimeException("solver exploded"));

        // when / then
        assertThatThrownBy(sut::createPlanningSolution)
                .isInstanceOf(RuntimeException.class)
                .hasMessage("solver exploded");
        verifyNoInteractions(persistenceInPort);
        verifyNoInteractions(solutionEventOutPort);
    }

    @Test
    @DisplayName("replanCurrentSolution_shouldReoptimizeTheCurrentPlanPersistItAndPublishTheSavedSolutionWhenALatestExists")
    void replanCurrentSolution_shouldReoptimizeCurrentPlanWhenLatestExists() {
        // given: a plan already exists. Re-planning must start from THAT solution (the single-argument
        // optimize overload), because it carries the pins the user just made - rebuilding from the
        // presets instead, as the REST endpoint does, would silently discard those pins.
        final PlanningSolution current = new PlanningSolution();
        current.setId(3L);
        final PlanningSolution optimizerResult = new PlanningSolution();
        final PlanningSolution saved = new PlanningSolution();
        saved.setId(4L);
        saved.setScore(new Score(0, 0, -5, true));
        when(persistenceInPort.getLatest()).thenReturn(Optional.of(current));
        when(planningUsecaseInPort.optimize(current)).thenReturn(optimizerResult);
        when(persistenceInPort.save(optimizerResult)).thenReturn(saved);

        // when
        final PlanningSolution result = sut.replanCurrentSolution();

        // then
        assertThat(result).isSameAs(saved);
        verify(planningUsecaseInPort).optimize(current);
        // the preset master data must not be touched on this branch - the current plan is the input.
        verify(planningUsecaseInPort, never()).optimize(anyList(), anyList());
        verifyNoInteractions(manageTalkPresetInPort);
        verifyNoInteractions(manageTimeslotPresetInPort);
        verify(persistenceInPort).save(optimizerResult);
        verify(solutionEventOutPort).solutionSaved(saved);
    }

    @Test
    @DisplayName("replanCurrentSolution_shouldFallBackToThePresetFlowPersistItAndPublishTheSavedSolutionWhenNoLatestExists")
    void replanCurrentSolution_shouldFallBackToPresetsWhenNoLatestExists() {
        // given: an empty database. The tool must still produce a plan, so it falls back to building
        // from the presets (the two-argument optimize overload) instead of from a non-existent plan.
        final List<TalkPreset> talkPresets = List.of();
        final List<TimeslotPreset> timeslotPresets = List.of();
        final PlanningSolution optimizerResult = new PlanningSolution();
        final PlanningSolution saved = new PlanningSolution();
        saved.setId(1L);
        when(persistenceInPort.getLatest()).thenReturn(Optional.empty());
        when(manageTalkPresetInPort.getAll()).thenReturn(talkPresets);
        when(manageTimeslotPresetInPort.getAll()).thenReturn(timeslotPresets);
        when(planningUsecaseInPort.optimize(talkPresets, timeslotPresets)).thenReturn(optimizerResult);
        when(persistenceInPort.save(optimizerResult)).thenReturn(saved);

        // when
        final PlanningSolution result = sut.replanCurrentSolution();

        // then
        assertThat(result).isSameAs(saved);
        verify(planningUsecaseInPort).optimize(talkPresets, timeslotPresets);
        // there is no current plan to re-solve, so the single-argument overload must not be invoked.
        verify(planningUsecaseInPort, never()).optimize(any(PlanningSolution.class));
        verify(persistenceInPort).save(optimizerResult);
        verify(solutionEventOutPort).solutionSaved(saved);
    }

    @Test
    @DisplayName("replanCurrentSolution_shouldPublishAndReturnTheSavedInstanceAndNotTheOptimizerResultWhichHasNoId")
    void replanCurrentSolution_shouldReturnAndPublishSavedInstanceNotOptimizerResult() {
        // given
        final PlanningSolution current = new PlanningSolution();
        current.setId(3L);
        final PlanningSolution optimizerResult = new PlanningSolution();
        final PlanningSolution saved = new PlanningSolution();
        saved.setId(7L);
        when(persistenceInPort.getLatest()).thenReturn(Optional.of(current));
        when(planningUsecaseInPort.optimize(current)).thenReturn(optimizerResult);
        when(persistenceInPort.save(optimizerResult)).thenReturn(saved);

        // when
        final PlanningSolution result = sut.replanCurrentSolution();

        // then: only the saved instance carries the generated id, so both the return value and the
        // published event must be that instance and never the id-less optimizer result.
        final ArgumentCaptor<PlanningSolution> captor = ArgumentCaptor.forClass(PlanningSolution.class);
        final InOrder inOrder = inOrder(persistenceInPort, solutionEventOutPort);
        inOrder.verify(persistenceInPort).save(optimizerResult);
        inOrder.verify(solutionEventOutPort).solutionSaved(captor.capture());
        assertThat(result).isSameAs(saved);
        assertThat(captor.getValue()).isSameAs(saved);
        assertThat(captor.getValue().getId()).isEqualTo(7L);
        assertThat(optimizerResult.getId()).isNull();
    }
}
