package org.example.conference.application.port.in;

import org.example.conference.domain.TimeslotPreset;

import java.util.List;
import java.util.Optional;

/**
 * Use case for managing user-maintained timeslot presets.
 */
public interface ManageTimeslotPresetInPort {

    List<TimeslotPreset> getAll();

    Optional<TimeslotPreset> getById(long id);

    TimeslotPreset create(TimeslotPreset preset);

    /**
     * @return the updated preset, or empty if no preset with the given id exists
     */
    Optional<TimeslotPreset> update(long id, TimeslotPreset preset);

    /**
     * @return {@code true} if a preset was deleted, {@code false} if none existed with that id
     */
    boolean delete(long id);
}
