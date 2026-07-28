package org.example.conference.adapter.in.restpreset;

import org.example.conference.api.model.TalkPresetRequest;
import org.example.conference.api.model.TalkPresetViewModel;
import org.example.conference.api.model.TimeslotPresetViewModel;
import org.example.conference.application.port.in.ManageTalkPresetInPort;
import org.example.conference.application.port.in.ManageTimeslotPresetInPort;
import org.example.conference.domain.TalkPreset;
import org.example.conference.domain.TimeslotPreset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PresetRestInAdapter")
class PresetRestInAdapterTest {

    @Mock
    private ManageTimeslotPresetInPort manageTimeslotPresetUseCase;
    @Mock
    private ManageTalkPresetInPort manageTalkPresetUseCase;

    @InjectMocks
    private PresetRestInAdapter sut;

    private static TimeslotPreset timeslotPreset(final long id) {
        return new TimeslotPreset(
                id, "Room 1", LocalTime.of(9, 0), LocalTime.of(10, 0), 100,
                false, false, null, null, null, null);
    }

    private static TalkPreset talkPreset(final long id) {
        return new TalkPreset(
                id, Duration.ofMinutes(45), "Reactive Java", "Speaker",
                false, false, 0, null, null, null, null, null, null);
    }

    @BeforeEach
    void bindRequest() {
        final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v1/preset/talk");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    @DisplayName("getTimeslotPresets should return 200 with the mapped list")
    void getTimeslotPresets_shouldReturn200() {
        // given
        when(manageTimeslotPresetUseCase.getAll()).thenReturn(List.of(timeslotPreset(1L)));

        // when
        final ResponseEntity<List<TimeslotPresetViewModel>> response = sut.getTimeslotPresets();

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).singleElement()
                .satisfies(vm -> assertThat(vm.getRoom()).isEqualTo("Room 1"));
    }

    @Test
    @DisplayName("getTimeslotPreset should return 404 when the preset does not exist")
    void getTimeslotPreset_shouldReturn404WhenMissing() {
        // given
        when(manageTimeslotPresetUseCase.getById(7L)).thenReturn(Optional.empty());

        // when
        final ResponseEntity<TimeslotPresetViewModel> response = sut.getTimeslotPreset(7L);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNull();
    }

    @Test
    @DisplayName("createTalkPreset should return 201 with a Location header and the created body")
    void createTalkPreset_shouldReturn201WithLocation() {
        // given
        final TalkPresetRequest request = new TalkPresetRequest().title("Reactive Java");
        when(manageTalkPresetUseCase.create(any())).thenReturn(talkPreset(42L));

        // when
        final ResponseEntity<TalkPresetViewModel> response = sut.createTalkPreset(request);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().getLocation()).isNotNull();
        assertThat(response.getHeaders().getLocation().getPath()).endsWith("/v1/preset/talk/42");
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isEqualTo(42L);
    }

    @Test
    @DisplayName("updateTalkPreset should return 200 when the preset exists")
    void updateTalkPreset_shouldReturn200WhenExists() {
        // given
        final TalkPresetRequest request = new TalkPresetRequest().title("Reactive Java");
        when(manageTalkPresetUseCase.update(eq(42L), any())).thenReturn(Optional.of(talkPreset(42L)));

        // when
        final ResponseEntity<TalkPresetViewModel> response = sut.updateTalkPreset(42L, request);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isEqualTo(42L);
    }

    @Test
    @DisplayName("updateTalkPreset should return 404 when the preset does not exist")
    void updateTalkPreset_shouldReturn404WhenMissing() {
        // given
        final TalkPresetRequest request = new TalkPresetRequest().title("Reactive Java");
        when(manageTalkPresetUseCase.update(eq(42L), any())).thenReturn(Optional.empty());

        // when
        final ResponseEntity<TalkPresetViewModel> response = sut.updateTalkPreset(42L, request);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("deleteTimeslotPreset should return 204 when deleted and 404 when missing")
    void deleteTimeslotPreset_shouldReflectExistence() {
        // given
        when(manageTimeslotPresetUseCase.delete(1L)).thenReturn(true);
        when(manageTimeslotPresetUseCase.delete(2L)).thenReturn(false);

        // when / then
        assertThat(sut.deleteTimeslotPreset(1L).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(sut.deleteTimeslotPreset(2L).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
