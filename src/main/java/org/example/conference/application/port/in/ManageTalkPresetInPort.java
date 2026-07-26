package org.example.conference.application.port.in;

import org.example.conference.domain.TalkPreset;

import java.util.List;
import java.util.Optional;

/**
 * Use case for managing user-maintained talk presets.
 */
public interface ManageTalkPresetInPort {

    List<TalkPreset> getAll();

    Optional<TalkPreset> getById(long id);

    TalkPreset create(TalkPreset preset);

    /**
     * @return the updated preset, or empty if no preset with the given id exists
     */
    Optional<TalkPreset> update(long id, TalkPreset preset);

    /**
     * @return {@code true} if a preset was deleted, {@code false} if none existed with that id
     */
    boolean delete(long id);
}
