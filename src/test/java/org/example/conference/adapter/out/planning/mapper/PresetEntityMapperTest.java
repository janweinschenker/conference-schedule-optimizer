package org.example.conference.adapter.out.planning.mapper;

import org.example.conference.adapter.out.preset.entity.TalkPresetEntity;
import org.example.conference.adapter.out.preset.entity.TimeslotPresetEntity;
import org.example.conference.adapter.out.preset.mapper.PresetEntityMapper;
import org.example.conference.domain.TalkPreset;
import org.example.conference.domain.TimeslotPreset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("PresetEntityMapper")
class PresetEntityMapperTest {

    private final PresetEntityMapper sut = PresetEntityMapper.INSTANCE;

    @Test
    @DisplayName("toEntity should map all timeslot preset fields")
    void toEntity_shouldMapAllTimeslotFields() {
        // given
        final TimeslotPreset preset = new TimeslotPreset(
                5L, "Room 7", LocalTime.of(9, 0), LocalTime.of(10, 0), 200,
                true, false, null, null, null, null);

        // when
        final TimeslotPresetEntity entity = sut.toEntity(preset);

        // then
        assertThat(entity.getId()).isEqualTo(5L);
        assertThat(entity.getRoom()).isEqualTo("Room 7");
        assertThat(entity.getStart()).isEqualTo(LocalTime.of(9, 0));
        assertThat(entity.getEnd()).isEqualTo(LocalTime.of(10, 0));
        assertThat(entity.getSeats()).isEqualTo(200);
        assertThat(entity.isBeamerAvailable()).isTrue();
        assertThat(entity.isFlipchartAvailable()).isFalse();
    }

    @Test
    @DisplayName("toDomain should map all timeslot preset fields including audit")
    void toDomain_shouldMapAllTimeslotFields() {
        // given
        final TimeslotPresetEntity entity = new TimeslotPresetEntity();
        entity.setId(5L);
        entity.setRoom("Room 7");
        entity.setStart(LocalTime.of(9, 0));
        entity.setEnd(LocalTime.of(10, 0));
        entity.setSeats(200);
        entity.setBeamerAvailable(true);
        entity.setFlipchartAvailable(false);
        entity.setCreatedBy("alice");

        // when
        final TimeslotPreset preset = sut.toDomain(entity);

        // then
        assertThat(preset.id()).isEqualTo(5L);
        assertThat(preset.room()).isEqualTo("Room 7");
        assertThat(preset.seats()).isEqualTo(200);
        assertThat(preset.beamerAvailable()).isTrue();
        assertThat(preset.createdBy()).isEqualTo("alice");
    }

    @Test
    @DisplayName("toEntity should map all talk preset fields")
    void toEntity_shouldMapAllTalkFields() {
        // given
        final TalkPreset preset = new TalkPreset(
                3L, Duration.ofMinutes(45), "Reactive Java", "Speaker 3",
                true, true, 42, java.time.LocalTime.of(9, 0), "Room 1", null, null, null, null);

        // when
        final TalkPresetEntity entity = sut.toEntity(preset);

        // then
        assertThat(entity.getId()).isEqualTo(3L);
        assertThat(entity.getDuration()).isEqualTo(Duration.ofMinutes(45));
        assertThat(entity.getTitle()).isEqualTo("Reactive Java");
        assertThat(entity.getSpeaker()).isEqualTo("Speaker 3");
        assertThat(entity.isBeamerRequired()).isTrue();
        assertThat(entity.isFlipchartRequired()).isTrue();
        assertThat(entity.getFavorites()).isEqualTo(42);
        assertThat(entity.getTimePreset()).isEqualTo(java.time.LocalTime.of(9, 0));
        assertThat(entity.getRoomPreset()).isEqualTo("Room 1");
    }

    @Test
    @DisplayName("toDomain should map all talk preset fields")
    void toDomain_shouldMapAllTalkFields() {
        // given
        final TalkPresetEntity entity = new TalkPresetEntity();
        entity.setId(3L);
        entity.setDuration(Duration.ofMinutes(45));
        entity.setTitle("Reactive Java");
        entity.setSpeaker("Speaker 3");
        entity.setBeamerRequired(true);
        entity.setFlipchartRequired(false);
        entity.setFavorites(37);
        entity.setTimePreset(java.time.LocalTime.of(14, 30));
        entity.setRoomPreset("Room 4");

        // when
        final TalkPreset preset = sut.toDomain(entity);

        // then
        assertThat(preset.id()).isEqualTo(3L);
        assertThat(preset.duration()).isEqualTo(Duration.ofMinutes(45));
        assertThat(preset.title()).isEqualTo("Reactive Java");
        assertThat(preset.beamerRequired()).isTrue();
        assertThat(preset.flipchartRequired()).isFalse();
        assertThat(preset.favorites()).isEqualTo(37);
        assertThat(preset.timePreset()).isEqualTo(java.time.LocalTime.of(14, 30));
        assertThat(preset.roomPreset()).isEqualTo("Room 4");
    }
}
