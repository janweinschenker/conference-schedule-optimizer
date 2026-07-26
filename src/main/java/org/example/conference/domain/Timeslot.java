package org.example.conference.domain;

import java.time.Instant;
import java.time.LocalTime;

/**
 * @param id                 the unique identifier of the timeslot
 * @param room               the name of the room
 * @param start              the start time of the timeslot
 * @param end                the end time of the timeslot
 * @param seats              the number of seats in the room
 * @param talk               the talk assigned to this room by the optimizer
 * @param beamerAvailable    true if a beamer is available
 * @param flipchartAvailable true if a flipchart is available
 */
public record Timeslot(
        Long id,
        String room,
        LocalTime start,
        LocalTime end,
        int seats,
        Talk talk,
        boolean beamerAvailable,
        boolean flipchartAvailable,
        PlanningSolution planningSolution,
        Instant created,
        Instant updated,
        String createdBy,
        String updatedBy) {

}
