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
                .asConstraint("Beamer required but not available");
    }

    Constraint flipchartRequired(final ConstraintFactory factory) {
        return factory.forEach(TalkAssignment.class)
                .filter(talk -> talk.isFlipchartRequired() && !talk.getTimeslot().isFlipchartAvailable())
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("Flipchart required but not available");
    }

    Constraint roomCapacity(final ConstraintFactory factory) {
        return factory.forEach(TalkAssignment.class)
                .filter(talk -> talk.getFavorites() > talk.getTimeslot().getSeats())
                .penalize(HardSoftScore.ONE_HARD,
                        talk -> talk.getFavorites() - talk.getTimeslot().getSeats())
                .asConstraint("Room capacity exceeded");
    }

    Constraint timeslotConflict(final ConstraintFactory factory) {
        return factory.forEachUniquePair(TalkAssignment.class,
                        Joiners.equal(talk -> talk.getTimeslot().getId()))
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("Two talks in the same timeslot");
    }

    Constraint speakerOverlap(final ConstraintFactory factory) {
        return factory.forEachUniquePair(TalkAssignment.class,
                        Joiners.equal(TalkAssignment::getSpeaker))
                .filter(ConferenceConstraintProvider::timeslotsOverlap)
                .penalize(HardSoftScore.ONE_HARD)
                .asConstraint("Speaker double-booked in overlapping timeslots");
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
                .asConstraint("Minimize wasted seats");
    }
}
