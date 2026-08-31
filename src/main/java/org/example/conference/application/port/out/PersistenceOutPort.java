package org.example.conference.application.port.out;

import org.example.conference.domain.PinFailureReason;
import org.example.conference.domain.PinResult;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Talk;

import java.util.List;
import java.util.Optional;

public interface PersistenceOutPort {

    List<Talk> getAllByPlanningSolution(Long planningSolution);

    /**
     * Persists a finished (solved) planning solution together with its talks, timeslots,
     * score and constraint matches as a new aggregate.
     *
     * @param solution the solved planning solution to persist
     * @return the persisted solution, including generated identifiers
     */
    PlanningSolution save(PlanningSolution solution);

    /**
     * @return the most recently created planning solution, or empty if none has been persisted yet
     */
    Optional<PlanningSolution> getLatest();

    /**
     * @param id the planning solution id
     * @return the planning solution with the given id, or empty if none exists
     */
    Optional<PlanningSolution> getById(Long id);

    /**
     * Pins a talk to a timeslot within the same schedule.
     * <p>
     * The talk gets both the timeslot foreign key (so the pin is visible immediately in
     * {@link #getLatest()}, the UI and the SSE feed) and the time/room presets copied from the
     * target slot (so it survives &mdash; and is honoured by &mdash; the next solver run). The
     * timeslot must belong to the same solution as the talk; a cross-solution pin is rejected
     * without writing anything.
     *
     * @param talkId     the talk to pin
     * @param timeslotId the timeslot to pin it to
     * @return a successful {@link PinResult} with the reloaded solution, or a failure naming the
     * specific cause ({@link PinFailureReason#TALK_NOT_FOUND}, {@link PinFailureReason#TIMESLOT_NOT_FOUND}
     * or {@link PinFailureReason#DIFFERENT_SOLUTIONS})
     */
    PinResult pinTalk(long talkId, long timeslotId);

    /**
     * Clears a talk's pin: removes the timeslot foreign key and <em>both</em> presets (time and
     * room), freeing the talk for the solver again.
     * <p>
     * Clearing the room preset also drops a room request that may originally have come from master
     * data; that is the accepted, documented semantic of an explicit unpin.
     *
     * @param talkId the talk to unpin
     * @return a successful {@link PinResult} with the reloaded solution, or a failure with
     * {@link PinFailureReason#TALK_NOT_FOUND} when no talk has that id
     */
    PinResult unpinTalk(long talkId);

    /**
     * Writes a freshly recomputed score onto the EXISTING aggregate, in place.
     * <p>
     * This is needed because {@link #save(PlanningSolution)} always INSERTs a brand-new aggregate
     * (its id is ignored) and can therefore never update an existing plan. After a pin re-scores the
     * saved plan, that plan's stored score is stale (it may falsely report feasible); this overwrites
     * the four solution score columns and the solution-level constraint matches, plus each talk's four
     * score columns and its constraint matches, on the already-persisted row. Every match collection
     * is {@code orphanRemoval = true}, so replacing the list contents is the intended mechanism.
     *
     * @param rescored the re-scored solution carrying the fresh score (its id identifies the row)
     * @return the updated solution, or empty when no solution has that id
     */
    Optional<PlanningSolution> updateScore(PlanningSolution rescored);
}
