package org.example.conference.adapter.out.planning;

import org.example.conference.adapter.out.preset.PresetPersistenceOutAdapter;
import org.example.conference.adapter.out.preset.TalkPresetRepository;
import org.example.conference.adapter.out.preset.TimeslotPresetRepository;
import org.example.conference.adapter.out.preset.entity.TalkPresetEntity;
import org.example.conference.adapter.out.preset.entity.TimeslotPresetEntity;
import org.example.conference.domain.TalkPreset;
import org.example.conference.domain.TimeslotPreset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PresetPersistenceOutAdapter")
class PresetPersistenceOutAdapterTest {

    @Mock
    private TimeslotPresetRepository timeslotPresetRepository;
    @Mock
    private TalkPresetRepository talkPresetRepository;

    @InjectMocks
    private PresetPersistenceOutAdapter sut;

    private static TimeslotPreset timeslotPreset(final long id) {
        return new TimeslotPreset(
                id, "Room 1", LocalTime.of(9, 0), LocalTime.of(10, 0), 100,
                false, false, null, null, null, null);
    }

    @Test
    @DisplayName("createTimeslotPreset should clear the id and persist a new record")
    void createTimeslotPreset_shouldClearIdAndPersist() {
        // given
        final TimeslotPreset preset = timeslotPreset(999L);
        when(timeslotPresetRepository.save(any())).thenAnswer(inv -> {
            final TimeslotPresetEntity e = inv.getArgument(0);
            assertThat(e.getId()).as("id must be cleared before persisting a new preset").isNull();
            e.setId(1L);
            return e;
        });

        // when
        final TimeslotPreset created = sut.createTimeslotPreset(preset);

        // then
        verify(timeslotPresetRepository).save(any());
        assertThat(created.id()).isEqualTo(1L);
        assertThat(created.room()).isEqualTo("Room 1");
    }

    @Test
    @DisplayName("updateTimeslotPreset should persist with the path id when the record exists")
    void updateTimeslotPreset_shouldPersistWithPathIdWhenExists() {
        // given
        when(timeslotPresetRepository.existsById(1L)).thenReturn(true);
        when(timeslotPresetRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // when
        final Optional<TimeslotPreset> updated = sut.updateTimeslotPreset(1L, timeslotPreset(999L));

        // then
        final ArgumentCaptor<TimeslotPresetEntity> captor = ArgumentCaptor.forClass(TimeslotPresetEntity.class);
        verify(timeslotPresetRepository).save(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(1L);
        assertThat(updated).isPresent();
    }

    @Test
    @DisplayName("updateTimeslotPreset should return empty and not persist when the record is missing")
    void updateTimeslotPreset_shouldReturnEmptyWhenMissing() {
        // given
        when(timeslotPresetRepository.existsById(1L)).thenReturn(false);

        // when
        final Optional<TimeslotPreset> updated = sut.updateTimeslotPreset(1L, timeslotPreset(999L));

        // then
        assertThat(updated).isEmpty();
        verify(timeslotPresetRepository, never()).save(any());
    }

    @Test
    @DisplayName("deleteTimeslotPreset should delete and return true when present, false when missing")
    void deleteTimeslotPreset_shouldReflectExistence() {
        // given
        when(timeslotPresetRepository.existsById(1L)).thenReturn(true);
        when(timeslotPresetRepository.existsById(2L)).thenReturn(false);

        // when / then
        assertThat(sut.deleteTimeslotPreset(1L)).isTrue();
        verify(timeslotPresetRepository).deleteById(1L);

        assertThat(sut.deleteTimeslotPreset(2L)).isFalse();
        verify(timeslotPresetRepository, never()).deleteById(2L);
    }

    @Test
    @DisplayName("findAllTalkPresets should map every entity returned by the repository")
    void findAllTalkPresets_shouldMapAll() {
        // given
        final TalkPresetEntity entity = new TalkPresetEntity();
        entity.setId(3L);
        entity.setTitle("Reactive Java");
        entity.setDuration(Duration.ofMinutes(30));
        when(talkPresetRepository.findAll()).thenReturn(List.of(entity));

        // when
        final List<TalkPreset> result = sut.findAllTalkPresets();

        // then
        assertThat(result).singleElement()
                .satisfies(p -> {
                    assertThat(p.id()).isEqualTo(3L);
                    assertThat(p.title()).isEqualTo("Reactive Java");
                });
    }

    @Test
    @DisplayName("deleteTalkPreset should return false without deleting when missing")
    void deleteTalkPreset_shouldReturnFalseWhenMissing() {
        // given
        when(talkPresetRepository.existsById(9L)).thenReturn(false);

        // when / then
        assertThat(sut.deleteTalkPreset(9L)).isFalse();
        verify(talkPresetRepository, never()).deleteById(any());
    }
}
