package org.example.conference.domain;

import java.time.Instant;
import java.util.List;

public record PlanningSolution(
        long id,
        List<Timeslot> timeslots,
        List<Talk> talks,
        Instant created,
        Instant updated,
        String createdBy,
        String updatedBy) {
}
