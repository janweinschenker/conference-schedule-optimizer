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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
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
}
