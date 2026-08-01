package org.example.conference.adapter.out.planning;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.conference.adapter.out.planning.entity.ConstraintMatchEntity;
import org.example.conference.adapter.out.planning.entity.PlanningSolutionEntity;
import org.example.conference.adapter.out.planning.entity.TalkEntity;
import org.example.conference.adapter.out.planning.entity.TimeslotEntity;
import org.example.conference.adapter.out.planning.mapper.TalkEntityMapper;
import org.example.conference.application.port.out.PersistenceOutPort;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Score;
import org.example.conference.domain.Talk;
import org.example.conference.domain.Timeslot;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class PersistenceOutAdapter implements PersistenceOutPort {

    private final PlanningSolutionRepository planningSolutionRepository;
    private final TimeslotRepository timeslotRepository;
    private final TalkRepository talkRepository;

    @Override
    @Transactional(readOnly = true)
    public List<Talk> getAllByPlanningSolution(final Long planningSolution) {
        return talkRepository.findAllByPlanningSolutionId(planningSolution)
                .stream()
                .map(TalkEntityMapper.INSTANCE::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public PlanningSolution save(final PlanningSolution solution) {
        final PlanningSolutionEntity entity = toNewEntity(solution);
        final PlanningSolutionEntity saved = planningSolutionRepository.save(entity);
        log.info("Persisted planning solution {} with score {}hard/{}medium/{}soft",
                saved.getId(), saved.getHardScore(), saved.getMediumScore(), saved.getSoftScore());
        return TalkEntityMapper.INSTANCE.toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PlanningSolution> getLatest() {
        return planningSolutionRepository.findTopByOrderByIdDesc()
                .map(TalkEntityMapper.INSTANCE::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PlanningSolution> getById(final Long id) {
        return planningSolutionRepository.findById(id)
                .map(TalkEntityMapper.INSTANCE::toDomain);
    }

    /**
     * Builds a fresh JPA aggregate from a solved solution, ensuring each talk references the same
     * {@link TimeslotEntity} instance held by the solution (so a timeslot is inserted once) and
     * wiring the bidirectional back-references required to populate the foreign keys.
     */
    private PlanningSolutionEntity toNewEntity(final PlanningSolution solution) {
        final PlanningSolutionEntity entity = new PlanningSolutionEntity();
        applyScore(entity, solution.getScore());
        entity.setConstraintMatches(toSolutionConstraintMatches(solution, entity));

        final Map<Long, TimeslotEntity> timeslotsById = new LinkedHashMap<>();
        for (final Timeslot timeslot : solution.getTimeslots()) {
            final TimeslotEntity timeslotEntity = TalkEntityMapper.INSTANCE.toEntity(timeslot);
            timeslotEntity.setPlanningSolution(entity);
            timeslotsById.put(timeslot.id(), timeslotEntity);
        }
        entity.setTimeslots(new ArrayList<>(timeslotsById.values()));

        final List<TalkEntity> talkEntities = new ArrayList<>();
        for (final Talk talk : solution.getTalks()) {
            final TalkEntity talkEntity = TalkEntityMapper.INSTANCE.toEntity(talk);
            talkEntity.setPlanningSolution(entity);
            talkEntity.setTimeslot(talk.timeslot() == null
                    ? null
                    : timeslotsById.get(talk.timeslot().id()));
            talkEntities.add(talkEntity);
        }
        entity.setTalks(talkEntities);

        return entity;
    }

    private List<ConstraintMatchEntity> toSolutionConstraintMatches(final PlanningSolution solution,
                                                                    final PlanningSolutionEntity entity) {
        if (solution.getConstraintMatches() == null) {
            return new ArrayList<>();
        }
        final List<ConstraintMatchEntity> matches = new ArrayList<>();
        solution.getConstraintMatches().forEach(match -> {
            final ConstraintMatchEntity matchEntity = TalkEntityMapper.INSTANCE.toEntity(match);
            matchEntity.setPlanningSolution(entity);
            matches.add(matchEntity);
        });
        return matches;
    }

    private void applyScore(final PlanningSolutionEntity entity, final Score score) {
        if (score == null) {
            return;
        }
        entity.setHardScore(score.hardScore());
        entity.setMediumScore(score.mediumScore());
        entity.setSoftScore(score.softScore());
        entity.setFeasible(score.feasible());
    }
}
