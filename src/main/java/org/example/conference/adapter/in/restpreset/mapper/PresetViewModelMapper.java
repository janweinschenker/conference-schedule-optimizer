package org.example.conference.adapter.in.restpreset.mapper;

import org.example.conference.api.model.TalkPresetRequest;
import org.example.conference.api.model.TalkPresetViewModel;
import org.example.conference.api.model.TimeslotPresetRequest;
import org.example.conference.api.model.TimeslotPresetViewModel;
import org.example.conference.domain.TalkPreset;
import org.example.conference.domain.TimeslotPreset;
import org.example.conference.infrastructure.mapper.CommonMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;

@Mapper(config = CommonMapperConfig.class)
public interface PresetViewModelMapper {

    PresetViewModelMapper INSTANCE = Mappers.getMapper(PresetViewModelMapper.class);

    @Mapping(target = "start", source = "start")
    @Mapping(target = "end", source = "end")
    TimeslotPresetViewModel toViewModel(TimeslotPreset preset);

    @Mapping(target = "durationMinutes", source = "duration")
    TalkPresetViewModel toViewModel(TalkPreset preset);

    default TimeslotPreset toDomain(final TimeslotPresetRequest request) {
        if (request == null) {
            return null;
        }
        return new TimeslotPreset(
                0L,
                request.getRoom(),
                toLocalTime(request.getStart()),
                toLocalTime(request.getEnd()),
                request.getSeats() == null ? 0 : request.getSeats(),
                Boolean.TRUE.equals(request.getBeamerAvailable()),
                Boolean.TRUE.equals(request.getFlipchartAvailable()),
                null, null, null, null);
    }

    default TalkPreset toDomain(final TalkPresetRequest request) {
        if (request == null) {
            return null;
        }
        return new TalkPreset(
                0L,
                toDuration(request.getDurationMinutes()),
                request.getTitle(),
                request.getSpeaker(),
                Boolean.TRUE.equals(request.getBeamerRequired()),
                Boolean.TRUE.equals(request.getFlipchartRequired()),
                request.getFavorites() == null ? 0 : request.getFavorites(),
                toLocalTime(request.getTimePreset()),
                emptyToNull(request.getRoomPreset()),
                null, null, null, null);
    }

    default String emptyToNull(final String value) {
        return value == null || value.isBlank() ? null : value;
    }

    default Long toMinutes(final Duration duration) {
        return duration == null ? null : duration.toMinutes();
    }

    default Duration toDuration(final Long minutes) {
        return minutes == null ? null : Duration.ofMinutes(minutes);
    }

    default String toTimeString(final LocalTime time) {
        return time == null ? null : time.toString();
    }

    default LocalTime toLocalTime(final String time) {
        return time == null || time.isBlank() ? null : LocalTime.parse(time);
    }

    default String toIsoString(final Instant instant) {
        return instant == null ? null : instant.toString();
    }
}
