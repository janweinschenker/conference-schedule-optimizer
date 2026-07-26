package org.example.conference.application.usecase;

import lombok.RequiredArgsConstructor;
import org.example.conference.application.port.in.ManageTimeslotPresetInPort;
import org.example.conference.application.port.out.PresetPersistenceOutPort;
import org.example.conference.domain.TimeslotPreset;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ManageTimeslotPresetUseCase implements ManageTimeslotPresetInPort {

    private final PresetPersistenceOutPort presetPersistenceOutPort;

    @Override
    public List<TimeslotPreset> getAll() {
        return presetPersistenceOutPort.findAllTimeslotPresets();
    }

    @Override
    public Optional<TimeslotPreset> getById(final long id) {
        return presetPersistenceOutPort.findTimeslotPreset(id);
    }

    @Override
    public TimeslotPreset create(final TimeslotPreset preset) {
        return presetPersistenceOutPort.createTimeslotPreset(preset);
    }

    @Override
    public Optional<TimeslotPreset> update(final long id, final TimeslotPreset preset) {
        return presetPersistenceOutPort.updateTimeslotPreset(id, preset);
    }

    @Override
    public boolean delete(final long id) {
        return presetPersistenceOutPort.deleteTimeslotPreset(id);
    }
}
