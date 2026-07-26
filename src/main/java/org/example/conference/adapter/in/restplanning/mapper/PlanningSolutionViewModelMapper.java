package org.example.conference.adapter.in.restplanning.mapper;

import org.example.conference.api.model.*;
import org.example.conference.domain.*;
import org.example.conference.infrastructure.mapper.CommonMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.time.Duration;
import java.time.LocalTime;

@Mapper(config = CommonMapperConfig.class)
public interface PlanningSolutionViewModelMapper {

    PlanningSolutionViewModelMapper INSTANCE = Mappers.getMapper(PlanningSolutionViewModelMapper.class);

    PlanningSolutionViewModel toViewModel(PlanningSolution planningSolution);

    @Mapping(target = "durationMinutes", source = "duration")
    TalkViewModel toViewModel(Talk talk);

    TimeslotViewModel toViewModel(Timeslot timeslot);

    ScoreViewModel toViewModel(Score score);

    ConstraintMatchViewModel toViewModel(ConstraintMatch constraintMatch);

    default Long toMinutes(final Duration duration) {
        return duration == null ? null : duration.toMinutes();
    }

    default String toTimeString(final LocalTime time) {
        return time == null ? null : time.toString();
    }
}
