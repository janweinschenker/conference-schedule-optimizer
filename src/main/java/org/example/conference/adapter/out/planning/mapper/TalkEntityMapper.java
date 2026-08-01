package org.example.conference.adapter.out.planning.mapper;

import org.example.conference.adapter.out.planning.entity.ConstraintMatchEntity;
import org.example.conference.adapter.out.planning.entity.PlanningSolutionEntity;
import org.example.conference.adapter.out.planning.entity.TalkEntity;
import org.example.conference.adapter.out.planning.entity.TimeslotEntity;
import org.example.conference.domain.*;
import org.example.conference.infrastructure.mapper.CommonMapperConfig;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.factory.Mappers;

@Mapper(config = CommonMapperConfig.class)
public interface TalkEntityMapper {

    TalkEntityMapper INSTANCE = Mappers.getMapper(TalkEntityMapper.class);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "hardScore", source = "score.hardScore")
    @Mapping(target = "mediumScore", source = "score.mediumScore")
    @Mapping(target = "softScore", source = "score.softScore")
    @Mapping(target = "feasible", source = "score.feasible")
    TalkEntity toEntity(Talk talk);

    @Mapping(target = "score", expression = "java(toScore(entity.getHardScore(), entity.getMediumScore(), entity.getSoftScore(), entity.getFeasible()))")
    @Mapping(target = "planningSolution", ignore = true)
    Talk toDomain(TalkEntity entity);

    @Mapping(target = "id", ignore = true)
    TimeslotEntity toEntity(Timeslot timeslot);

    @Mapping(target = "talk", ignore = true)
    @Mapping(target = "planningSolution", ignore = true)
    Timeslot toDomain(TimeslotEntity entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "hardScore", source = "score.hardScore")
    @Mapping(target = "mediumScore", source = "score.mediumScore")
    @Mapping(target = "softScore", source = "score.softScore")
    @Mapping(target = "feasible", source = "score.feasible")
    PlanningSolutionEntity toEntity(PlanningSolution planningSolution);

    @Mapping(target = "score", expression = "java(toScore(entity.getHardScore(), entity.getMediumScore(), entity.getSoftScore(), entity.getFeasible()))")
    PlanningSolution toDomain(PlanningSolutionEntity entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "talk", ignore = true)
    @Mapping(target = "planningSolution", ignore = true)
    ConstraintMatchEntity toEntity(ConstraintMatch constraintMatch);

    ConstraintMatch toDomain(ConstraintMatchEntity entity);

    default Score toScore(final Integer hardScore, final Integer mediumScore,
                          final Integer softScore, final Boolean feasible) {
        if (hardScore == null || softScore == null || feasible == null) {
            return null;
        }
        // medium_score is nullable and was added after hard/soft/feasible; a legacy row solved
        // before the migration has no medium score, which is equivalent to "nothing unscheduled" (0).
        return new Score(hardScore, mediumScore == null ? 0 : mediumScore, softScore, feasible);
    }

    /**
     * Sets the owning talk back-reference on each of its constraint matches.
     */
    @AfterMapping
    default void linkConstraintMatches(@MappingTarget final TalkEntity entity) {
        if (entity.getConstraintMatches() != null) {
            entity.getConstraintMatches().forEach(match -> match.setTalk(entity));
        }
    }

    /**
     * Sets the owning planning solution back-reference on each of its constraint matches.
     */
    @AfterMapping
    default void linkConstraintMatches(@MappingTarget final PlanningSolutionEntity entity) {
        if (entity.getConstraintMatches() != null) {
            entity.getConstraintMatches().forEach(match -> match.setPlanningSolution(entity));
        }
    }
}
