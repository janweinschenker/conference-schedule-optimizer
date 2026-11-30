package org.example.conference.adapter.out.optimizer.mapper;

import ai.timefold.solver.core.api.score.HardMediumSoftScore;
import ai.timefold.solver.core.api.score.analysis.ConstraintAnalysis;
import ai.timefold.solver.core.api.score.analysis.ScoreAnalysis;
import ai.timefold.solver.core.api.score.constraint.ConstraintMatchTotal;
import ai.timefold.solver.core.api.score.constraint.Indictment;
import org.example.conference.adapter.out.optimizer.solver.ConferenceSolution;
import org.example.conference.adapter.out.optimizer.solver.SolverTimeslot;
import org.example.conference.adapter.out.optimizer.solver.TalkAssignment;
import org.example.conference.domain.*;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Maps between the framework-free domain model and the Timefold solver model.
 * <p>
 * Kept as a plain hand-written mapper (instead of MapStruct) because the domain records carry
 * bidirectional back-references that would otherwise map cyclically; here we only translate the
 * fields the solver needs and re-attach the chosen timeslot plus the score explanation afterwards.
 */
public final class ConferenceSolutionMapper {

    private static final Comparator<ConstraintAnalysis<?>> BY_CONSTRAINT_NAME =
            Comparator.comparing(ConstraintAnalysis::constraintId);

    private ConferenceSolutionMapper() {
    }

    /**
     * Builds the solver model for an <em>unsolved</em> problem: each talk's timeslot is derived
     * purely from its presets (see {@link #matchPreset}), so a talk is pre-assigned only when it is
     * pinned. Every other talk starts unassigned and is placed by the solver.
     */
    public static ConferenceSolution toSolver(final PlanningSolution domain) {
        return toSolver(domain, ConferenceSolutionMapper::toTalkAssignment);
    }

    /**
     * Builds the solver model for an <em>already-assigned</em> plan: each talk's timeslot is seeded
     * from {@code talk.timeslot()} (matched by id against the built {@link SolverTimeslot} list),
     * exactly as it was last saved.
     * <p>
     * This must exist alongside {@link #toSolver} because {@link #toSolver} derives a talk's timeslot
     * only from its presets via {@link #matchPreset} and <em>ignores</em> {@code talk.timeslot()}
     * entirely. Feeding a saved plan through {@link #toSolver} would therefore present nearly every
     * talk as UNASSIGNED (the solver placed them, so they carry no presets) and produce a wildly
     * wrong score dominated by the medium {@code talkNotScheduled} penalty. {@code toAssignedSolver}
     * seeds the previously chosen slot instead, so the exact plan can be re-scored in place (see
     * {@code OptimizerOutPort#score}). Pinning still derives from {@link #matchPreset} and
     * {@link #resolveRoomPreset} is unchanged, so the two mappers cannot drift apart on those.
     */
    public static ConferenceSolution toAssignedSolver(final PlanningSolution domain) {
        return toSolver(domain, ConferenceSolutionMapper::toAssignedTalkAssignment);
    }

    private static ConferenceSolution toSolver(final PlanningSolution domain,
                                               final TalkAssignmentFactory talkFactory) {
        final List<SolverTimeslot> timeslots = domain.getTimeslots().stream()
                .map(ConferenceSolutionMapper::toSolverTimeslot)
                .toList();

        final List<TalkAssignment> talks = domain.getTalks().stream()
                .map(talk -> talkFactory.create(talk, timeslots))
                .toList();

        return new ConferenceSolution(talks, timeslots);
    }

    /**
     * Turns a domain talk into a solver {@link TalkAssignment}, given the timeslot list of the same
     * solution. The only thing that differs between {@link #toSolver} and {@link #toAssignedSolver}
     * is how the initial timeslot is chosen, so the rest of the mapping is captured here once.
     */
    @FunctionalInterface
    private interface TalkAssignmentFactory {
        TalkAssignment create(Talk talk, List<SolverTimeslot> timeslots);
    }

    /**
     * Rebuilds a domain {@link PlanningSolution} from the solved model, re-attaching each talk's
     * chosen timeslot and the score explanation while preserving all original (audit and
     * descriptive) fields.
     *
     * @param solved      the solved solver model
     * @param original    the original (unsolved) domain solution, used to preserve untouched fields
     * @param explanation the Timefold score explanation (overall score, per-constraint totals, per-talk indictments)
     */
    public static PlanningSolution toDomain(final ConferenceSolution solved,
                                            final PlanningSolution original,
                                            final ScoreAnalysis<HardMediumSoftScore> explanation) {
        final Map<Long, Talk> originalTalks = original.getTalks().stream()
                .collect(Collectors.toMap(Talk::id, Function.identity()));
        final Map<Long, Timeslot> originalTimeslots = original.getTimeslots().stream()
                .collect(Collectors.toMap(Timeslot::id, Function.identity()));
        final Map<Object, Indictment<HardMediumSoftScore>> indictments = explanation.getIndictmentMap();

        final List<Talk> assignedTalks = solved.getTalks().stream()
                .map(assignment -> toExplainedTalk(assignment, originalTalks, originalTimeslots, indictments))
                .toList();

        final Score solutionScore = toScore(explanation.getScore());
        final List<ConstraintMatch> solutionMatches = explanation.constraintMap().values().stream()
                .map(ca -> ca.matches())
                .sorted(BY_CONSTRAINT_NAME)
                .toList();

        return new PlanningSolution(
                original.getId(),
                original.getTimeslots(),
                assignedTalks,
                original.getCreated(),
                original.getUpdated(),
                original.getCreatedBy(),
                original.getUpdatedBy(),
                solutionScore,
                solutionMatches);
    }

    private static Talk toExplainedTalk(final TalkAssignment assignment,
                                        final Map<Long, Talk> originalTalks,
                                        final Map<Long, Timeslot> originalTimeslots,
                                        final Map<Object, Indictment<HardMediumSoftScore>> indictments) {
        final Timeslot assignedTimeslot = assignment.getTimeslot() == null
                ? null
                : originalTimeslots.get(assignment.getTimeslot().getId());

        final Indictment<HardMediumSoftScore> indictment = indictments.get(assignment);
        final Score score = indictment == null
                ? new Score(0, 0, 0, true)
                : toScore(indictment.getScore());
        final List<ConstraintMatch> matches = indictment == null
                ? List.of()
                : indictment.getConstraintMatchSet().stream()
                .map(ConferenceSolutionMapper::toConstraintMatch)
                .sorted(BY_CONSTRAINT_NAME)
                .toList();

        return withExplanation(originalTalks.get(assignment.getId()), assignedTimeslot, score, matches);
    }

    private static SolverTimeslot toSolverTimeslot(final Timeslot timeslot) {
        return new SolverTimeslot(
                timeslot.id(),
                timeslot.room(),
                timeslot.start(),
                timeslot.end(),
                timeslot.seats(),
                timeslot.beamerAvailable(),
                timeslot.flipchartAvailable());
    }

    /**
     * Unsolved mapping: the initial timeslot is the pin derived from the presets (or {@code null}),
     * so only a pinned talk starts assigned.
     */
    private static TalkAssignment toTalkAssignment(final Talk talk, final List<SolverTimeslot> timeslots) {
        final SolverTimeslot pinnedTimeslot = matchPreset(talk, timeslots);
        return buildAssignment(talk, timeslots, pinnedTimeslot, pinnedTimeslot != null);
    }

    /**
     * Assigned mapping: the initial timeslot is seeded from {@code talk.timeslot()} (matched by id),
     * so a saved plan is reproduced as-is, while {@code isPinned()} still comes from the presets.
     */
    private static TalkAssignment toAssignedTalkAssignment(final Talk talk, final List<SolverTimeslot> timeslots) {
        final boolean pinned = matchPreset(talk, timeslots) != null;
        final SolverTimeslot seededTimeslot = matchTimeslotById(talk.timeslot(), timeslots);
        return buildAssignment(talk, timeslots, seededTimeslot, pinned);
    }

    private static TalkAssignment buildAssignment(final Talk talk, final List<SolverTimeslot> timeslots,
                                                  final SolverTimeslot timeslot, final boolean pinned) {
        return new TalkAssignment(
                talk.id(),
                talk.title(),
                talk.speaker(),
                talk.beamerRequired(),
                talk.flipchartRequired(),
                talk.favorites(),
                pinned,
                timeslot,
                talk.timePreset(),
                resolveRoomPreset(talk, timeslots));
    }

    /**
     * Matches an already-assigned domain timeslot to the corresponding solver timeslot by id.
     *
     * @return the matching {@link SolverTimeslot}, or {@code null} when the talk carries no timeslot
     * (it stays unassigned) or none in the list shares its id
     */
    private static SolverTimeslot matchTimeslotById(final Timeslot timeslot, final List<SolverTimeslot> timeslots) {
        if (timeslot == null) {
            return null;
        }
        return timeslots.stream()
                .filter(candidate -> candidate.getId() == timeslot.id())
                .findFirst()
                .orElse(null);
    }

    /**
     * Resolves a talk's requested room to a room preset the solver constraint can trust: returns the
     * requested room name when at least one timeslot actually offers that room, otherwise
     * {@code null}. The comparison is exact - case-sensitive and untrimmed - matching
     * {@link #matchPreset} and the constraint, so a room name is either spelled exactly as the
     * conference spells it or treated as a room that does not exist.
     * <p>
     * The existence check lives here, at mapping time, rather than in the {@code timePresetHonored}
     * constraint on purpose. Both the start-time and the room rule now share that single hard
     * constraint. Filtering out non-existent rooms inside the constraint (e.g. with {@code ifExists}
     * against the timeslots) would drop the talk from the <em>whole</em> constraint stream and would
     * therefore also wrongly suppress a genuine <em>time</em> violation on the very same talk.
     * Resolving the room to {@code null} up front keeps the two rules independent: a bogus room is
     * silently ignored while a real time preset is still enforced.
     */
    private static String resolveRoomPreset(final Talk talk, final List<SolverTimeslot> timeslots) {
        if (talk.roomPreset() == null) {
            return null;
        }
        final boolean roomExists = timeslots.stream()
                .anyMatch(timeslot -> talk.roomPreset().equals(timeslot.getRoom()));
        return roomExists ? talk.roomPreset() : null;
    }

    /**
     * Resolves a talk's preset to a concrete solver timeslot to pin, but only when it uniquely and
     * immovably identifies one - i.e. when <em>both</em> a start time and a room are requested and a
     * timeslot matches both.
     * <p>
     * A time-only preset (no room) deliberately does <em>not</em> pin: pinning it would lock the
     * talk to the first matching timeslot, and two talks sharing a start time would both pin to the
     * same immovable slot - an unsolvable hard conflict. Its start time is instead honored by the
     * hard {@code timePresetHonored} constraint, leaving the room free for the solver to choose.
     * <p>
     * Returns {@code null} (no pin) when the talk has no time preset, no room preset, or no timeslot
     * matches both the requested start time and room.
     */
    private static SolverTimeslot matchPreset(final Talk talk, final List<SolverTimeslot> timeslots) {
        if (talk.timePreset() == null || talk.roomPreset() == null) {
            return null;
        }
        return timeslots.stream()
                .filter(timeslot -> talk.timePreset().equals(timeslot.getStart()))
                .filter(timeslot -> talk.roomPreset().equals(timeslot.getRoom()))
                .findFirst()
                .orElse(null);
    }

    private static Talk withExplanation(final Talk talk, final Timeslot timeslot,
                                        final Score score, final List<ConstraintMatch> matches) {
        return new Talk(
                talk.id(),
                talk.duration(),
                talk.title(),
                talk.speaker(),
                talk.beamerRequired(),
                talk.flipchartRequired(),
                talk.favorites(),
                talk.timePreset(),
                talk.roomPreset(),
                talk.planningSolution(),
                timeslot,
                talk.created(),
                talk.updated(),
                talk.createdBy(),
                talk.updatedBy(),
                score,
                matches);
    }

    private static Score toScore(final HardMediumSoftScore score) {
        return new Score(score.hardScore(), score.mediumScore(), score.softScore(), score.isFeasible());
    }

    private static ConstraintMatch toConstraintMatch(
            final ai.timefold.solver.core.api.score.constraint.ConstraintMatch<HardMediumSoftScore> match) {
        return new ConstraintMatch(
                match.getConstraintRef().constraintName(),
                match.getScore().hardScore(),
                match.getScore().mediumScore(),
                match.getScore().softScore());
    }

    private static ConstraintMatch toConstraintMatch(final ConstraintMatchTotal<HardMediumSoftScore> total) {
        return new ConstraintMatch(
                total.getConstraintRef().constraintName(),
                total.getScore().hardScore(),
                total.getScore().mediumScore(),
                total.getScore().softScore());
    }

    /**
     * Turns a domain talk into a solver {@link TalkAssignment}, given the timeslot list of the same
     * solution. The only thing that differs between {@link #toSolver} and {@link #toAssignedSolver}
     * is how the initial timeslot is chosen, so the rest of the mapping is captured here once.
     */
    @FunctionalInterface
    private interface TalkAssignmentFactory {
        TalkAssignment create(Talk talk, List<SolverTimeslot> timeslots);
    }
}
