package org.example.conference.adapter.out.persistence;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.conference.adapter.out.persistence.mapper.TalkEntityMapper;
import org.example.conference.application.port.out.PersistenceOutPort;
import org.example.conference.domain.Talk;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Nullable
public class PersistenceOutAdapter implements PersistenceOutPort {

    private final PlanningSolutionRepository planningSolutionRepository;
    private final TimeslotRepository timeslotRepository;
    private final TalkRepository talkRepository;

    @Override
    public List<Talk> getAllByPlanningSolution(final Long planningSolution) {
        return talkRepository.findAllByPlanningSolutionId(planningSolution)
                .stream()
                .map(TalkEntityMapper.INSTANCE::toDomain)
                .toList();
    }
}
