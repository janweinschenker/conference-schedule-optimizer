package org.example.conference.application.port.in;

import org.example.conference.domain.ScenarioResult;

import java.util.Optional;

public interface ScenarioUsecaseInPort {

    /**
     * Explores moving a talk to a different timeslot: pins the talk to the target timeslot,
     * re-solves the whole schedule and reports the resulting score against the baseline (the
     * current plan). Does not persist anything — it is a read-only hypothetical.
     *
     * @param planningSolutionId the plan to base the scenario on, or {@code null} to use the latest
     * @param talkId             the talk to move
     * @param timeslotId         the timeslot to pin the talk to
     * @return the scenario outcome, or empty if the plan, talk or timeslot does not exist
     */
    Optional<ScenarioResult> whatIfMove(Long planningSolutionId, long talkId, long timeslotId);
}
