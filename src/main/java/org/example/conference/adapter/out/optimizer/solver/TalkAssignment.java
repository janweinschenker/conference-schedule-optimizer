package org.example.conference.adapter.out.optimizer.solver;

import ai.timefold.solver.core.api.domain.common.PlanningId;
import ai.timefold.solver.core.api.domain.entity.PlanningEntity;
import ai.timefold.solver.core.api.domain.entity.PlanningPin;
import ai.timefold.solver.core.api.domain.variable.PlanningVariable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalTime;

/**
 * Timefold planning entity: a talk whose {@link #timeslot} is chosen by the solver.
 * <p>
 * Must be mutable (the solver reassigns {@link #timeslot} while searching), which is why the
 * immutable domain {@code Talk} record cannot be annotated directly and is mapped to this class.
 * <p>
 * When {@link #pinned} is {@code true} the {@link #timeslot} is pre-set and locked: the solver is
 * forbidden to reassign it. This backs the preset-pinning feature (a talk pinned to a start time,
 * and optionally a room, that matches an existing timeslot).
 * <p>
 * The {@link #timeslot} variable {@linkplain PlanningVariable#allowsUnassigned() allows unassigned}
 * values: when the conference is over-booked (more talks than bookable slots) an excess talk is
 * left with a {@code null} timeslot rather than being forced to double-book an occupied slot. That
 * over-booking then surfaces as an unscheduled talk (see the medium-level {@code talkNotScheduled}
 * constraint) instead of an unsolvable hard timeslot conflict. Dropping a talk therefore always
 * outranks any soft-level packing gain, because medium is weighed before soft.
 */
@PlanningEntity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TalkAssignment {

    @PlanningId
    private long id;
    private String title;
    private String speaker;
    private boolean beamerRequired;
    private boolean flipchartRequired;
    private int favorites;

    @PlanningPin
    private boolean pinned;

    @PlanningVariable(allowsUnassigned = true)
    private SolverTimeslot timeslot;

    /**
     * Optional requested start time (a "time preset") that is honored by the hard
     * {@code timePresetHonored} constraint rather than by pinning, so the solver still gets to
     * choose the room. {@code null} when the talk carries no time preset. Declared last so the
     * Lombok {@code @AllArgsConstructor} accepts it as the trailing argument.
     */
    private LocalTime timePreset;

    /**
     * Optional requested room name (a "room preset") that is honored by the hard
     * {@code timePresetHonored} constraint alongside the {@link #timePreset}. {@code null} when the
     * talk requested no room, <em>or</em> when the requested room does not exist in the conference:
     * that non-existent room is resolved away to {@code null} at mapping time (see
     * {@code ConferenceSolutionMapper#resolveRoomPreset}), so a non-{@code null} value here is
     * guaranteed to name a real room. Declared last so the Lombok {@code @AllArgsConstructor}
     * accepts it as the trailing argument.
     */
    private String roomPreset;
}
