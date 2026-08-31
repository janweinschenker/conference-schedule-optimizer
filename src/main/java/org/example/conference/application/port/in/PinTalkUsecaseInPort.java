package org.example.conference.application.port.in;

import org.example.conference.domain.PinResult;

public interface PinTalkUsecaseInPort {

    /**
     * Pins a talk to a timeslot in the saved plan, re-scores the plan as it now stands (the pin may
     * make it infeasible) and announces the change so subscribers (the SSE feed) see it immediately.
     * Unlike a what-if scenario, this mutates the persisted schedule and keeps the talk in that slot
     * on subsequent planning runs.
     *
     * @param talkId     the talk to pin
     * @param timeslotId the timeslot to pin it to; must belong to the talk's own schedule
     * @return a {@link PinResult} carrying the updated solution on success, or the specific failure
     * cause when the talk or timeslot does not exist or they belong to different solutions
     */
    PinResult pin(long talkId, long timeslotId);

    /**
     * Clears a talk's pin (its timeslot and both presets), re-scores the resulting plan and announces
     * the change. The talk is free for the solver again on the next run.
     *
     * @param talkId the talk to unpin
     * @return a {@link PinResult} carrying the updated solution on success, or a failure when no talk
     * has that id
     */
    PinResult unpin(long talkId);
}
