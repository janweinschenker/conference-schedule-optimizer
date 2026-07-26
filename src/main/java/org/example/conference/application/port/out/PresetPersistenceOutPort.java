package org.example.conference.application.port.out;

import org.example.conference.domain.TalkPreset;
import org.example.conference.domain.TimeslotPreset;

import java.util.List;
import java.util.Optional;

/**
 * Outbound port for persisting user-maintained talk and timeslot presets.
 */
public interface PresetPersistenceOutPort {

    List<TimeslotPreset> findAllTimeslotPresets();

    Optional<TimeslotPreset> findTimeslotPreset(long id);

    TimeslotPreset createTimeslotPreset(TimeslotPreset preset);

    /**
     * Updates the timeslot preset with the given id.
     *
     * @return the updated preset, or empty if no preset with that id exists
     */
    Optional<TimeslotPreset> updateTimeslotPreset(long id, TimeslotPreset preset);

    /**
     * @return {@code true} if a preset was deleted, {@code false} if none existed with that id
     */
    boolean deleteTimeslotPreset(long id);

    List<TalkPreset> findAllTalkPresets();

    Optional<TalkPreset> findTalkPreset(long id);

    TalkPreset createTalkPreset(TalkPreset preset);

    /**
     * Updates the talk preset with the given id.
     *
     * @return the updated preset, or empty if no preset with that id exists
     */
    Optional<TalkPreset> updateTalkPreset(long id, TalkPreset preset);

    /**
     * @return {@code true} if a preset was deleted, {@code false} if none existed with that id
     */
    boolean deleteTalkPreset(long id);
}
