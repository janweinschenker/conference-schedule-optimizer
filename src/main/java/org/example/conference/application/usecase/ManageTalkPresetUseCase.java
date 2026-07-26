package org.example.conference.application.usecase;

import lombok.RequiredArgsConstructor;
import org.example.conference.application.port.in.ManageTalkPresetInPort;
import org.example.conference.application.port.out.PresetPersistenceOutPort;
import org.example.conference.domain.TalkPreset;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ManageTalkPresetUseCase implements ManageTalkPresetInPort {

    private final PresetPersistenceOutPort presetPersistenceOutPort;

    @Override
    public List<TalkPreset> getAll() {
        return presetPersistenceOutPort.findAllTalkPresets();
    }

    @Override
    public Optional<TalkPreset> getById(final long id) {
        return presetPersistenceOutPort.findTalkPreset(id);
    }

    @Override
    public TalkPreset create(final TalkPreset preset) {
        return presetPersistenceOutPort.createTalkPreset(preset);
    }

    @Override
    public Optional<TalkPreset> update(final long id, final TalkPreset preset) {
        return presetPersistenceOutPort.updateTalkPreset(id, preset);
    }

    @Override
    public boolean delete(final long id) {
        return presetPersistenceOutPort.deleteTalkPreset(id);
    }
}
