package org.example.conference.domain;

import java.time.Duration;
import java.time.Instant;

/**
 *
 * @param id                the unique identifier of the talk
 * @param duration          the duration of the talk
 * @param title             the title of the talk
 * @param speaker           the name of the speaker
 * @param beamerRequired    is a beamer required?
 * @param flipchartRequired is a flipchart required?
 * @param favorites         how many attendees favorited this talk?
 * @param timeslot          the timeslot that was assigned to this talk by the optimizer
 */
public record Talk(
        long id,
        Duration duration,
        String title,
        String speaker,
        boolean beamerRequired,
        boolean flipchartRequired,
        int favorites,
        PlanningSolution planningSolution,
        Timeslot timeslot,
        Instant created,
        Instant updated,
        String createdBy,
        String updatedBy) {
}
