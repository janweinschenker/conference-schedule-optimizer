package org.example.conference.domain;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;

public record TalkPreset(long id,
                         Duration duration,
                         String title,
                         String speaker,
                         boolean beamerRequired,
                         boolean flipchartRequired,
                         int favorites,
                         LocalTime timePreset,
                         String roomPreset,
                         Instant created,
                         Instant updated,
                         String createdBy,
                         String updatedBy) {
}
