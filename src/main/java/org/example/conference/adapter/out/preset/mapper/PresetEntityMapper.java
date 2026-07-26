package org.example.conference.adapter.out.preset.mapper;

import org.example.conference.adapter.out.preset.entity.TalkPresetEntity;
import org.example.conference.adapter.out.preset.entity.TimeslotPresetEntity;
import org.example.conference.domain.TalkPreset;
import org.example.conference.domain.TimeslotPreset;
import org.example.conference.infrastructure.mapper.CommonMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper(config = CommonMapperConfig.class)
public interface PresetEntityMapper {

    PresetEntityMapper INSTANCE = Mappers.getMapper(PresetEntityMapper.class);

    TimeslotPresetEntity toEntity(TimeslotPreset preset);

    TimeslotPreset toDomain(TimeslotPresetEntity entity);

    TalkPresetEntity toEntity(TalkPreset preset);

    TalkPreset toDomain(TalkPresetEntity entity);
}
