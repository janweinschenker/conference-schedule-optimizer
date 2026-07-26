package org.example.conference.domain;

import java.time.Instant;
import java.time.LocalTime;

public record TimeslotPreset(long id,
                             String room,
                             LocalTime start,
                             LocalTime end,
                             int seats,
                             boolean beamerAvailable,
                             boolean flipchartAvailable,
                             Instant created,
                             Instant updated,
                             String createdBy,
                             String updatedBy) {
}
