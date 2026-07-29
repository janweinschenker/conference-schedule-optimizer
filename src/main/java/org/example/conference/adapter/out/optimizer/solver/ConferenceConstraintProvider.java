package org.example.conference.adapter.out.optimizer.solver;

import ai.timefold.solver.core.api.score.buildin.hardsoft.HardSoftScore;
import ai.timefold.solver.core.api.score.stream.Constraint;
import ai.timefold.solver.core.api.score.stream.ConstraintFactory;
import ai.timefold.solver.core.api.score.stream.ConstraintProvider;
import ai.timefold.solver.core.api.score.stream.Joiners;
import org.jspecify.annotations.NullMarked;

/**
 * Defines the rules for assigning talks to timeslots.
 * <ul>
 *     <li>Hard: a required beamer / flipchart must be available in the assigned room.</li>
 *     <li>Hard: the room must seat at least as many attendees as favorited the talk.</li>
 *     <li>Hard: two talks must not share the same timeslot.</li>
 *     <li>Hard: a speaker must not be assigned to overlapping timeslots.</li>
 *     <li>Soft: prefer rooms that fit closely (minimize wasted seats).</li>
 * </ul>
 */
@NullMarked
public class ConferenceConstraintProvider implements ConstraintProvider {

    /** Constraint group for rules that must never be broken; also used as the catalogue type. */
    public static final String HARD = "HARD";

    /** Constraint group for preferences the solver optimizes once all hard rules hold. */
    public static final String SOFT = "SOFT";

    @Override
    public Constraint[] defineConstraints(final ConstraintFactory factory) {
        return new Constraint[]{
                beamerRequired(factory),
                flipchartRequired(factory),
                roomCapacity(factory),
                timeslotConflict(factory),
                speakerOverlap(factory),
                minimizeWastedSeats(factory),
        };
    }

    Constraint beamerRequired(final ConstraintFactory factory) {
        return factory.forEach(TalkAssignment.class)
                .filter(talk -> talk.isBeamerRequired() && !talk.getTimeslot().isBeamerAvailable())
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraintDescribed("Beamer required but not available", """
                        A talk that requires a beamer must be scheduled in a room that has one. \
                        Flat penalty of 1 hard point per violating talk.""", HARD);
    }

    Constraint flipchartRequired(final ConstraintFactory factory) {
        return factory.forEach(TalkAssignment.class)
                .filter(talk -> talk.isFlipchartRequired() && !talk.getTimeslot().isFlipchartAvailable())
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraintDescribed("Flipchart required but not available", """
                        A talk that requires a flipchart must be scheduled in a room that has one. \
                        Flat penalty of 1 hard point per violating talk.""", HARD);
    }

    Constraint roomCapacity(final ConstraintFactory factory) {
        return factory.forEach(TalkAssignment.class)
                .filter(talk -> talk.getFavorites() > talk.getTimeslot().getSeats())
                .penalize(HardSoftScore.ONE_HARD,
                        talk -> talk.getFavorites() - talk.getTimeslot().getSeats())
                .asConstraintDescribed("Room capacity exceeded", """
                        The room must seat at least as many attendees as favorited the talk \
                        (favorites model the expected attendance). The penalty scales with the \
                        number of missing seats (favorites minus seats), so heavily oversubscribed \
                        talks are corrected first.""", HARD);
    }

    Constraint timeslotConflict(final ConstraintFactory factory) {
        return factory.forEachUniquePair(TalkAssignment.class,
                        Joiners.equal(talk -> talk.getTimeslot().getId()))
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraintDescribed("Two talks in the same timeslot", """
                        A timeslot is a room at a given time and can host at most one talk. \
                        Flat penalty of 1 hard point per conflicting pair of talks.""", HARD);
    }

    Constraint speakerOverlap(final ConstraintFactory factory) {
        return factory.forEachUniquePair(TalkAssignment.class,
                        Joiners.equal(TalkAssignment::getSpeaker))
                .filter(ConferenceConstraintProvider::timeslotsOverlap)
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraintDescribed("Speaker double-booked in overlapping timeslots", """
                        The same speaker must not hold two talks whose timeslots overlap in time. \
                        The rooms may differ - only the time overlap matters. Flat penalty of \
                        1 hard point per conflicting pair of talks.""", HARD);
    }

    private static boolean timeslotsOverlap(final TalkAssignment left, final TalkAssignment right) {
        final SolverTimeslot leftSlot = left.getTimeslot();
        final SolverTimeslot rightSlot = right.getTimeslot();
        return leftSlot.getStart().isBefore(rightSlot.getEnd())
                && rightSlot.getStart().isBefore(leftSlot.getEnd());
    }

    Constraint minimizeWastedSeats(final ConstraintFactory factory) {
        return factory.forEach(TalkAssignment.class)
                .filter(talk -> talk.getTimeslot().getSeats() >= talk.getFavorites())
                .penalize(HardSoftScore.ONE_SOFT,
                        talk -> talk.getTimeslot().getSeats() - talk.getFavorites())
                .asConstraintDescribed("Minimize wasted seats", """
                        Prefer rooms that fit the audience closely. The penalty scales with the \
                        number of empty seats (room seats minus favorites), so large rooms are not \
                        wasted on small talks. Only applies when the room is big enough - otherwise \
                        "Room capacity exceeded" applies instead.""", SOFT);
    }
}
