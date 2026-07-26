package org.example.conference.application.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.conference.application.port.in.PlanningUsecaseInPort;
import org.example.conference.application.port.out.OptimizerOutPort;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.TalkPreset;
import org.example.conference.domain.TimeslotPreset;
import org.jspecify.annotations.NullMarked;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@NullMarked
@Slf4j
public class PlanningUsecase implements PlanningUsecaseInPort {

    private final OptimizerOutPort optimizerOutPort;

    @Override
    public PlanningSolution optimize(final PlanningSolution planningSolution) {
        return optimizerOutPort.optimize(planningSolution);
    }

    @Override
    public PlanningSolution optimize(final List<TalkPreset> talkPresets, final List<TimeslotPreset> timeslotPresets) {
        return optimizerOutPort.optimize(talkPresets, timeslotPresets);
    }
}
