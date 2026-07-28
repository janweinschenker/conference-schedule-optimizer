package org.example.conference.domain;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

/**
 *
 * @param id                the unique identifier of the talk
 * @param duration          the duration of the talk
 * @param title             the title of the talk
 * @param speaker           the name of the speaker
 * @param beamerRequired    is a beamer required?
 * @param flipchartRequired is a flipchart required?
 * @param favorites         how many attendees favorited this talk?
 * @param timePreset        optional pinned start time; when a matching timeslot exists the solver locks the talk to it
 * @param roomPreset        optional pinned room name; only honored together with {@code timePreset}
 * @param timeslot          the timeslot that was assigned to this talk by the optimizer
 * @param score             the score contribution of this talk (its indictment), or {@code null} if not yet solved
 * @param constraintMatches the constraint matches this talk is involved in, explaining its placement
 */
public record Talk(
        Long id,
        Duration duration,
        String title,
        String speaker,
        boolean beamerRequired,
        boolean flipchartRequired,
        int favorites,
        LocalTime timePreset,
        String roomPreset,
        PlanningSolution planningSolution,
        Timeslot timeslot,
        Instant created,
        Instant updated,
        String createdBy,
        String updatedBy,
        Score score,
        List<ConstraintMatch> constraintMatches) {
}
