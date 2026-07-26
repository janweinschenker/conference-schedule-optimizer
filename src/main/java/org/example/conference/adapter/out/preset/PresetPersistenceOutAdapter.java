package org.example.conference.adapter.out.preset;

import lombok.RequiredArgsConstructor;
import org.example.conference.adapter.out.preset.entity.TalkPresetEntity;
import org.example.conference.adapter.out.preset.entity.TimeslotPresetEntity;
import org.example.conference.adapter.out.preset.mapper.PresetEntityMapper;
import org.example.conference.application.port.out.PresetPersistenceOutPort;
import org.example.conference.domain.TalkPreset;
import org.example.conference.domain.TimeslotPreset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PresetPersistenceOutAdapter implements PresetPersistenceOutPort {

    private final TimeslotPresetRepository timeslotPresetRepository;
    private final TalkPresetRepository talkPresetRepository;

    @Override
    @Transactional(readOnly = true)
    public List<TimeslotPreset> findAllTimeslotPresets() {
        return timeslotPresetRepository.findAll().stream()
                .map(PresetEntityMapper.INSTANCE::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TimeslotPreset> findTimeslotPreset(final long id) {
        return timeslotPresetRepository.findById(id)
                .map(PresetEntityMapper.INSTANCE::toDomain);
    }

    @Override
    @Transactional
    public TimeslotPreset createTimeslotPreset(final TimeslotPreset preset) {
        final TimeslotPresetEntity entity = PresetEntityMapper.INSTANCE.toEntity(preset);
        entity.setId(null);
        return PresetEntityMapper.INSTANCE.toDomain(timeslotPresetRepository.save(entity));
    }

    @Override
    @Transactional
    public Optional<TimeslotPreset> updateTimeslotPreset(final long id, final TimeslotPreset preset) {
        if (!timeslotPresetRepository.existsById(id)) {
            return Optional.empty();
        }
        final TimeslotPresetEntity entity = PresetEntityMapper.INSTANCE.toEntity(preset);
        entity.setId(id);
        return Optional.of(PresetEntityMapper.INSTANCE.toDomain(timeslotPresetRepository.save(entity)));
    }

    @Override
    @Transactional
    public boolean deleteTimeslotPreset(final long id) {
        if (!timeslotPresetRepository.existsById(id)) {
            return false;
        }
        timeslotPresetRepository.deleteById(id);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TalkPreset> findAllTalkPresets() {
        return talkPresetRepository.findAll().stream()
                .map(PresetEntityMapper.INSTANCE::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TalkPreset> findTalkPreset(final long id) {
        return talkPresetRepository.findById(id)
                .map(PresetEntityMapper.INSTANCE::toDomain);
    }

    @Override
    @Transactional
    public TalkPreset createTalkPreset(final TalkPreset preset) {
        final TalkPresetEntity entity = PresetEntityMapper.INSTANCE.toEntity(preset);
        entity.setId(null);
        return PresetEntityMapper.INSTANCE.toDomain(talkPresetRepository.save(entity));
    }

    @Override
    @Transactional
    public Optional<TalkPreset> updateTalkPreset(final long id, final TalkPreset preset) {
        if (!talkPresetRepository.existsById(id)) {
            return Optional.empty();
        }
        final TalkPresetEntity entity = PresetEntityMapper.INSTANCE.toEntity(preset);
        entity.setId(id);
        return Optional.of(PresetEntityMapper.INSTANCE.toDomain(talkPresetRepository.save(entity)));
    }

    @Override
    @Transactional
    public boolean deleteTalkPreset(final long id) {
        if (!talkPresetRepository.existsById(id)) {
            return false;
        }
        talkPresetRepository.deleteById(id);
        return true;
    }
}
