package org.example.conference.adapter.in.restexplain;

import lombok.RequiredArgsConstructor;
import org.example.conference.adapter.in.restexplain.mapper.ExplanationViewModelMapper;
import org.example.conference.api.ExplainApi;
import org.example.conference.api.model.ExplanationRequest;
import org.example.conference.api.model.ExplanationViewModel;
import org.example.conference.application.port.in.ExplainUsecaseInPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ExplainRestInAdapter implements ExplainApi {

    private final ExplainUsecaseInPort explainUsecase;

    @Override
    public ResponseEntity<ExplanationViewModel> explainPlanningSolution(final ExplanationRequest explanationRequest) {
        return explainUsecase.explain(ExplanationViewModelMapper.INSTANCE.toQuery(explanationRequest))
                .map(ExplanationViewModelMapper.INSTANCE::toViewModel)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
