package org.example.conference.domain;

import java.time.Duration;
import java.time.Instant;

public record TalkPreset(long id,
                         Duration duration,
                         String title,
                         String speaker,
                         boolean beamerRequired,
                         boolean flipchartRequired,
                         int favorites,
                         Instant created,
                         Instant updated,
                         String createdBy,
                         String updatedBy) {
}
