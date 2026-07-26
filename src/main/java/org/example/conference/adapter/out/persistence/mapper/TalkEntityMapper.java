package org.example.conference.adapter.out.persistence.mapper;

import org.example.conference.adapter.out.persistence.entity.PlanningSolutionEntity;
import org.example.conference.adapter.out.persistence.entity.TalkEntity;
import org.example.conference.adapter.out.persistence.entity.TimeslotEntity;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Talk;
import org.example.conference.domain.Timeslot;
import org.example.conference.infrastructure.mapper.CommonMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper(config = CommonMapperConfig.class)
public interface TalkEntityMapper {

    TalkEntityMapper INSTANCE = Mappers.getMapper(TalkEntityMapper.class);

    TalkEntity toEntity(Talk talk);

    Talk toDomain(TalkEntity entity);

    TimeslotEntity toEntity(Timeslot timeslot);

    Timeslot toDomain(Timeslot timeslot);

    PlanningSolutionEntity toEntity(PlanningSolution planningSolution);

    PlanningSolution toDomain(PlanningSolutionEntity entity);
}
