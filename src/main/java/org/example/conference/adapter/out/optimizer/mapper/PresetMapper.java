package org.example.conference.adapter.out.optimizer.mapper;

import org.example.conference.domain.Talk;
import org.example.conference.domain.TalkPreset;
import org.example.conference.domain.Timeslot;
import org.example.conference.domain.TimeslotPreset;
import org.example.conference.infrastructure.mapper.CommonMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper(config = CommonMapperConfig.class)
public interface PresetMapper {

    PresetMapper INSTANCE = Mappers.getMapper(PresetMapper.class);

    @Mapping(target = "favorites", ignore = true)
    @Mapping(target = "planningSolution", ignore = true)
    @Mapping(target = "timeslot", ignore = true)
    @Mapping(target = "score", ignore = true)
    @Mapping(target = "constraintMatches", ignore = true)
    Talk toTalk(TalkPreset talkPreset);

    @Mapping(target = "talk", ignore = true)
    @Mapping(target = "planningSolution", ignore = true)
    Timeslot toTimeslot(TimeslotPreset timeslotPreset);
}
