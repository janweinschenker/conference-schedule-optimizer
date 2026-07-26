package org.example.conference.adapter.in.restplanning;

import lombok.RequiredArgsConstructor;
import org.example.conference.adapter.in.restplanning.mapper.PlanningSolutionViewModelMapper;
import org.example.conference.api.PlanningsolutionApi;
import org.example.conference.api.model.PlanningSolutionViewModel;
import org.example.conference.application.port.in.GetLatestPlanningSolutionInPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PlanningSolutionRestInAdapter implements PlanningsolutionApi {

    private final GetLatestPlanningSolutionInPort getLatestPlanningSolutionUseCase;

    @Override
    public ResponseEntity<PlanningSolutionViewModel> getLatestPlanningSolution() {
        return getLatestPlanningSolutionUseCase.getLatest()
                .map(PlanningSolutionViewModelMapper.INSTANCE::toViewModel)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
