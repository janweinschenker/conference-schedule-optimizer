package org.example.conference.adapter.out.planning;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.conference.adapter.out.planning.entity.ConstraintMatchEntity;
import org.example.conference.adapter.out.planning.entity.PlanningSolutionEntity;
import org.example.conference.adapter.out.planning.entity.TalkEntity;
import org.example.conference.adapter.out.planning.entity.TimeslotEntity;
import org.example.conference.adapter.out.planning.mapper.TalkEntityMapper;
import org.example.conference.application.port.out.PersistenceOutPort;
import org.example.conference.domain.PinFailureReason;
import org.example.conference.domain.PinResult;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Score;
import org.example.conference.domain.Talk;
import org.example.conference.domain.Timeslot;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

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
     * Pins a talk to a timeslot by writing BOTH the timeslot foreign key and the time/room presets.
     * <p>
     * The FK makes the pin visible at once in {@code getLatest}/the UI/the SSE feed, but it is the
     * presets that actually keep the talk pinned: {@code ConferenceSolutionMapper.toSolver} ignores
     * {@code talk.timeslot()} entirely and derives the solver state from {@code timePreset} +
     * {@code roomPreset} only, so both must be set from the target slot for the pin to survive the
     * next planning run (and, with both present, to make the talk immovable in Timefold).
     * <p>
     * A cross-solution pin is rejected: pointing the FK at a slot the talk's own solution does not
     * own would corrupt the aggregate. The assigned {@link TimeslotEntity} is already managed (it was
     * loaded via the repository), so no new timeslot row is inserted despite the cascade.
     */
    @Override
    @Transactional
    public PinResult pinTalk(final long talkId, final long timeslotId) {
        final Optional<TalkEntity> talk = talkRepository.findById(talkId);
        if (talk.isEmpty()) {
            return PinResult.failure(PinFailureReason.TALK_NOT_FOUND);
        }
        final Optional<TimeslotEntity> timeslot = timeslotRepository.findById(timeslotId);
        if (timeslot.isEmpty()) {
            return PinResult.failure(PinFailureReason.TIMESLOT_NOT_FOUND);
        }

        final TalkEntity talkEntity = talk.get();
        final TimeslotEntity timeslotEntity = timeslot.get();
        final Long talkSolutionId = solutionIdOf(talkEntity.getPlanningSolution());
        final Long timeslotSolutionId = solutionIdOf(timeslotEntity.getPlanningSolution());
        if (talkSolutionId == null || !talkSolutionId.equals(timeslotSolutionId)) {
            return PinResult.failure(PinFailureReason.DIFFERENT_SOLUTIONS);
        }

        talkEntity.setTimeslot(timeslotEntity);
        talkEntity.setTimePreset(timeslotEntity.getStart());
        talkEntity.setRoomPreset(timeslotEntity.getRoom());
        talkRepository.save(talkEntity);

        return planningSolutionRepository.findById(talkSolutionId)
                .map(TalkEntityMapper.INSTANCE::toDomain)
                .map(PinResult::success)
                .orElseGet(() -> PinResult.failure(PinFailureReason.DIFFERENT_SOLUTIONS));
    }

    /**
     * Clears a talk's pin by wiping the timeslot foreign key and BOTH presets, so the solver is free
     * to place the talk again on the next run. Dropping the room preset also discards a room request
     * that may have originated from master data &mdash; the accepted semantic of an explicit unpin.
     */
    @Override
    @Transactional
    public PinResult unpinTalk(final long talkId) {
        final Optional<TalkEntity> talk = talkRepository.findById(talkId);
        if (talk.isEmpty()) {
            return PinResult.failure(PinFailureReason.TALK_NOT_FOUND);
        }

        final TalkEntity talkEntity = talk.get();
        talkEntity.setTimeslot(null);
        talkEntity.setTimePreset(null);
        talkEntity.setRoomPreset(null);
        talkRepository.save(talkEntity);

        final Long solutionId = solutionIdOf(talkEntity.getPlanningSolution());
        if (solutionId == null) {
            return PinResult.failure(PinFailureReason.TALK_NOT_FOUND);
        }
        return planningSolutionRepository.findById(solutionId)
                .map(TalkEntityMapper.INSTANCE::toDomain)
                .map(PinResult::success)
                .orElseGet(() -> PinResult.failure(PinFailureReason.TALK_NOT_FOUND));
    }

    /**
     * Overwrites the score of an existing aggregate in place, because {@link #save} can only ever
     * INSERT a new one. Loads the persisted solution by id, replaces its four score columns and its
     * solution-level constraint matches, and does the same for each of its talks (matched by id). The
     * match collections are {@code orphanRemoval = true}, so clearing and refilling each list is what
     * deletes the obsolete rows and inserts the fresh ones.
     */
    @Override
    @Transactional
    public Optional<PlanningSolution> updateScore(final PlanningSolution rescored) {
        return planningSolutionRepository.findById(rescored.getId())
                .map(existing -> applyRescore(existing, rescored));
    }

    private PlanningSolution applyRescore(final PlanningSolutionEntity existing,
                                          final PlanningSolution rescored) {
        applyScore(existing, rescored.getScore());
        replaceSolutionConstraintMatches(existing, rescored);
        applyTalkScores(existing, rescored);
        return TalkEntityMapper.INSTANCE.toDomain(existing);
    }

    private void replaceSolutionConstraintMatches(final PlanningSolutionEntity existing,
                                                  final PlanningSolution rescored) {
        existing.getConstraintMatches().clear();
        if (rescored.getConstraintMatches() == null) {
            return;
        }
        rescored.getConstraintMatches().forEach(match -> {
            final ConstraintMatchEntity matchEntity = TalkEntityMapper.INSTANCE.toEntity(match);
            matchEntity.setPlanningSolution(existing);
            existing.getConstraintMatches().add(matchEntity);
        });
    }

    private void applyTalkScores(final PlanningSolutionEntity existing, final PlanningSolution rescored) {
        final Map<Long, TalkEntity> talksById = existing.getTalks().stream()
                .collect(Collectors.toMap(TalkEntity::getId, Function.identity()));
        for (final Talk talk : rescored.getTalks()) {
            final TalkEntity talkEntity = talksById.get(talk.id());
            if (talkEntity == null) {
                continue;
            }
            applyScore(talkEntity, talk.score());
            replaceTalkConstraintMatches(talkEntity, talk);
        }
    }

    private void replaceTalkConstraintMatches(final TalkEntity talkEntity, final Talk talk) {
        talkEntity.getConstraintMatches().clear();
        if (talk.constraintMatches() == null) {
            return;
        }
        talk.constraintMatches().forEach(match -> {
            final ConstraintMatchEntity matchEntity = TalkEntityMapper.INSTANCE.toEntity(match);
            matchEntity.setTalk(talkEntity);
            talkEntity.getConstraintMatches().add(matchEntity);
        });
    }

    /**
     * Both {@code planning_solution_id} columns are nullable, so an orphaned row is representable and
     * a raw {@code getPlanningSolution().getId()} would throw instead of declining. A {@code null} on
     * either side means membership cannot be established, which is treated exactly like a mismatch -
     * two orphans are not "the same solution".
     */
    private Long solutionIdOf(final PlanningSolutionEntity solution) {
        return solution == null ? null : solution.getId();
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

    private void applyScore(final TalkEntity entity, final Score score) {
        if (score == null) {
            return;
        }
        entity.setHardScore(score.hardScore());
        entity.setMediumScore(score.mediumScore());
        entity.setSoftScore(score.softScore());
        entity.setFeasible(score.feasible());
    }
}
