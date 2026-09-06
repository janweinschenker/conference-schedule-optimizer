package org.example.conference.adapter.out.optimizer.solver;

import ai.timefold.solver.core.api.score.HardMediumSoftScore;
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
 *     <li>Hard: a talk with a requested start time and/or room must be scheduled at that time
 *     and/or in that room.</li>
 *     <li>Medium: avoid leaving a talk unscheduled, weighted by how many favorited it.</li>
 *     <li>Soft: prefer rooms that fit closely (minimize wasted seats).</li>
 * </ul>
 */
@NullMarked
public class ConferenceConstraintProvider implements ConstraintProvider {

    /** Constraint group for rules that must never be broken; also used as the catalogue type. */
    public static final String HARD = "HARD";

    /**
     * Constraint group for the "schedule every talk that fits" level. It outranks {@link #SOFT}, so
     * a talk is only ever left unscheduled under genuine over-booking, never to tidy up room sizes.
     */
    public static final String MEDIUM = "MEDIUM";

    /** Constraint group for preferences the solver optimizes once all hard/medium rules hold. */
    public static final String SOFT = "SOFT";

    @Override
    public Constraint[] defineConstraints(final ConstraintFactory factory) {
        return new Constraint[]{
                beamerRequired(factory),
                flipchartRequired(factory),
                roomCapacity(factory),
                timeslotConflict(factory),
                speakerOverlap(factory),
                timePresetHonored(factory),
                minimizeWastedSeats(factory),
                talkNotScheduled(factory),
        };
    }

    Constraint beamerRequired(final ConstraintFactory factory) {
        return factory.forEach(TalkAssignment.class)
                .filter(talk -> talk.isBeamerRequired() && !talk.getTimeslot().isBeamerAvailable())
                .penalize(HardMediumSoftScore.ONE_HARD)
                .asConstraint("Beamer required but not available");
    }

    Constraint flipchartRequired(final ConstraintFactory factory) {
        return factory.forEach(TalkAssignment.class)
                .filter(talk -> talk.isFlipchartRequired() && !talk.getTimeslot().isFlipchartAvailable())
                .penalize(HardMediumSoftScore.ONE_HARD)
                .asConstraint("Flipchart required but not available");
    }

    Constraint roomCapacity(final ConstraintFactory factory) {
        return factory.forEach(TalkAssignment.class)
                .filter(talk -> talk.getFavorites() > talk.getTimeslot().getSeats())
                .penalize(HardMediumSoftScore.ONE_HARD,
                        talk -> talk.getFavorites() - talk.getTimeslot().getSeats())
                .asConstraint("Room capacity exceeded");
    }

    Constraint timeslotConflict(final ConstraintFactory factory) {
        return factory.forEachUniquePair(TalkAssignment.class,
                        Joiners.equal(talk -> talk.getTimeslot().getId()))
                .penalize(HardMediumSoftScore.ONE_HARD)
                .asConstraint("Two talks in the same timeslot");
    }

    Constraint speakerOverlap(final ConstraintFactory factory) {
        return factory.forEachUniquePair(TalkAssignment.class,
                        Joiners.equal(TalkAssignment::getSpeaker))
                .filter(ConferenceConstraintProvider::timeslotsOverlap)
                .penalize(HardMediumSoftScore.ONE_HARD)
                .asConstraint("Speaker double-booked in overlapping timeslots");
    }

    private static boolean timeslotsOverlap(final TalkAssignment left, final TalkAssignment right) {
        final SolverTimeslot leftSlot = left.getTimeslot();
        final SolverTimeslot rightSlot = right.getTimeslot();
        return leftSlot.getStart().isBefore(rightSlot.getEnd())
                && rightSlot.getStart().isBefore(leftSlot.getEnd());
    }

    /**
     * Hard: a talk that requests a specific start time (a "time preset") and/or a specific room (a
     * "room preset") must be scheduled in a timeslot that matches every request it made.
     * <p>
     * A time preset used to be enforced by pinning the talk to a concrete timeslot before solving.
     * That was wrong for a time-only preset (no room requested): two talks wanting the same start
     * time were both pinned to the <em>same</em> timeslot and, being immovable, could never be
     * pulled apart - an unsolvable hard timeslot conflict. Enforcing the requests as a hard
     * constraint instead leaves the free part of the choice (the room for a time-only preset, the
     * time for a room-only preset) to the solver, so the talks can share a start time in different
     * rooms while still landing exactly where the organizer asked. Unassigned talks are excluded via
     * {@code forEach} (leaving an over-booked talk unscheduled is handled separately by
     * {@code talkNotScheduled}). A requested room that names no room in the conference is dropped to
     * {@code null} at mapping time and therefore silently ignored here. The penalty is the number of
     * unmet presets (1 for a wrong time, 1 for a wrong room, 2 when both are wrong).
     * <p>
     * A request can be unsatisfiable in combination even though each part is individually valid -
     * e.g. an existing room whose every timeslot starts at a different time than the requested one,
     * or a room too small for the talk. The solver then has to break something, and because leaving
     * the talk unscheduled costs only medium points while breaking this rule costs hard points, it
     * will drop the talk rather than place it against the request.
     */
    Constraint timePresetHonored(final ConstraintFactory factory) {
        return factory.forEach(TalkAssignment.class)
                .filter(ConferenceConstraintProvider::hasUnmetPreset)
                .penalize(HardMediumSoftScore.ONE_HARD, ConferenceConstraintProvider::unmetPresetCount)
                .asConstraint("Talk not at its requested start time or room");
    }

    private static boolean hasUnmetPreset(final TalkAssignment talk) {
        return timePresetUnmet(talk) || roomPresetUnmet(talk);
    }

    private static int unmetPresetCount(final TalkAssignment talk) {
        int count = 0;
        if (timePresetUnmet(talk)) {
            count++;
        }
        if (roomPresetUnmet(talk)) {
            count++;
        }
        return count;
    }

    private static boolean timePresetUnmet(final TalkAssignment talk) {
        return talk.getTimePreset() != null
                && !talk.getTimePreset().equals(talk.getTimeslot().getStart());
    }

    private static boolean roomPresetUnmet(final TalkAssignment talk) {
        return talk.getRoomPreset() != null
                && !talk.getRoomPreset().equals(talk.getTimeslot().getRoom());
    }

    Constraint minimizeWastedSeats(final ConstraintFactory factory) {
        return factory.forEach(TalkAssignment.class)
                .filter(talk -> talk.getTimeslot().getSeats() >= talk.getFavorites())
                .penalize(HardMediumSoftScore.ONE_SOFT,
                        talk -> talk.getTimeslot().getSeats() - talk.getFavorites())
                .asConstraint("Minimize wasted seats");
    }

    /**
     * Medium: penalize leaving a talk unscheduled, weighted by how many attendees favorited it.
     * <p>
     * The conference can be over-booked (more talks than bookable timeslots). Because a timeslot
     * physically hosts at most one talk (the hard {@code timeslotConflict} rule), an excess talk
     * cannot be squeezed in - one of them must go unscheduled. Making "no timeslot" a legal,
     * penalized outcome (rather than forcing every talk into a slot and double-booking) lets the
     * solver drop the <em>least-wanted</em> talk: the penalty equals the talk's {@code favorites},
     * so cutting a talk 3 people wanted costs less than cutting one 80 people wanted.
     * <p>
     * This is a <b>medium</b> constraint, one level above the soft {@code minimizeWastedSeats}. That
     * separation is deliberate and lexicographic: scheduling a talk always outranks packing rooms
     * efficiently, so the solver will never drop a talk that could still be placed merely to reduce
     * wasted seats. A talk is unscheduled only when the conference is genuinely over-booked. Using a
     * dedicated score level rather than a large soft multiplier avoids a brittle magic number.
     * <p>
     * This uses {@code forEachIncludingUnassigned} because, by definition, it scores talks with a
     * {@code null} timeslot, which the plain {@code forEach} would filter out.
     */
    Constraint talkNotScheduled(final ConstraintFactory factory) {
        return factory.forEachIncludingUnassigned(TalkAssignment.class)
                .filter(talk -> talk.getTimeslot() == null)
                .penalize(HardMediumSoftScore.ONE_MEDIUM, TalkAssignment::getFavorites)
                .asConstraint("Talk left unscheduled");
    }
}
