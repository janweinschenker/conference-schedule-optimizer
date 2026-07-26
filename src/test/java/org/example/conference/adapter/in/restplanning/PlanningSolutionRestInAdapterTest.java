package org.example.conference.adapter.in.restplanning;

import org.example.conference.api.model.PlanningSolutionViewModel;
import org.example.conference.application.port.in.GetLatestPlanningSolutionInPort;
import org.example.conference.domain.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PlanningSolutionRestInAdapter")
class PlanningSolutionRestInAdapterTest {

    @Mock
    private GetLatestPlanningSolutionInPort getLatestPlanningSolutionUseCase;

    @InjectMocks
    private PlanningSolutionRestInAdapter sut;

    @Test
    @DisplayName("getLatestPlanningSolution_shouldReturn200WithMappedBodyWhenSolutionPresent")
    void getLatestPlanningSolution_shouldReturn200WithMappedBodyWhenSolutionPresent() {
        // given
        final Timeslot timeslot = new Timeslot(
                1L, "Room 4", LocalTime.of(15, 0), LocalTime.of(16, 0), 300,
                null, true, true, null, null, null, null, null);
        final Talk talk = new Talk(
                7L, Duration.ofMinutes(45), "AI Everywhere", "Speaker 7",
                false, false, 250, null, timeslot, null, null, null, null,
                new Score(0, -50, true),
                List.of(new ConstraintMatch("Minimize wasted seats", 0, -50)));
        final PlanningSolution solution = new PlanningSolution(
                99L, List.of(timeslot), List.of(talk), null, null, null, null,
                new Score(0, -50, true),
                List.of(new ConstraintMatch("Minimize wasted seats", 0, -50)));
        when(getLatestPlanningSolutionUseCase.getLatest()).thenReturn(Optional.of(solution));

        // when
        final ResponseEntity<PlanningSolutionViewModel> response = sut.getLatestPlanningSolution();

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isEqualTo(99L);
        assertThat(response.getBody().getScore().getFeasible()).isTrue();
        assertThat(response.getBody().getTalks()).hasSize(1);
        assertThat(response.getBody().getTalks().getFirst().getTitle()).isEqualTo("AI Everywhere");
        assertThat(response.getBody().getTalks().getFirst().getTimeslot().getRoom()).isEqualTo("Room 4");
        assertThat(response.getBody().getTimeslots()).hasSize(1);
    }

    @Test
    @DisplayName("getLatestPlanningSolution_shouldReturn404WhenNoSolutionExists")
    void getLatestPlanningSolution_shouldReturn404WhenNoSolutionExists() {
        // given
        when(getLatestPlanningSolutionUseCase.getLatest()).thenReturn(Optional.empty());

        // when
        final ResponseEntity<PlanningSolutionViewModel> response = sut.getLatestPlanningSolution();

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNull();
    }
}
