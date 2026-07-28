package org.example.conference.adapter.in.restexplain.mapper;

import org.example.conference.api.model.ExplanationRequest;
import org.example.conference.api.model.ExplanationViewModel;
import org.example.conference.domain.Explanation;
import org.example.conference.domain.ExplanationQuery;
import org.example.conference.infrastructure.mapper.CommonMapperConfig;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper(config = CommonMapperConfig.class)
public interface ExplanationViewModelMapper {

    ExplanationViewModelMapper INSTANCE = Mappers.getMapper(ExplanationViewModelMapper.class);

    ExplanationQuery toQuery(ExplanationRequest request);

    ExplanationViewModel toViewModel(Explanation explanation);
}
