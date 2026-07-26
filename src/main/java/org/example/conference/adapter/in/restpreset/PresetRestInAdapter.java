package org.example.conference.adapter.in.restpreset;

import lombok.RequiredArgsConstructor;
import org.example.conference.adapter.in.restpreset.mapper.PresetViewModelMapper;
import org.example.conference.api.PresetApi;
import org.example.conference.api.model.TalkPresetRequest;
import org.example.conference.api.model.TalkPresetViewModel;
import org.example.conference.api.model.TimeslotPresetRequest;
import org.example.conference.api.model.TimeslotPresetViewModel;
import org.example.conference.application.port.in.ManageTalkPresetInPort;
import org.example.conference.application.port.in.ManageTimeslotPresetInPort;
import org.example.conference.domain.TalkPreset;
import org.example.conference.domain.TimeslotPreset;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class PresetRestInAdapter implements PresetApi {

    private final ManageTimeslotPresetInPort manageTimeslotPresetUseCase;
    private final ManageTalkPresetInPort manageTalkPresetUseCase;
    private final PresetViewModelMapper mapper = PresetViewModelMapper.INSTANCE;

    // ---- Timeslot presets ------------------------------------------------

    private static URI location(final long id) {
        return ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
    }

    @Override
    public ResponseEntity<List<TimeslotPresetViewModel>> getTimeslotPresets() {
        return ResponseEntity.ok(manageTimeslotPresetUseCase.getAll().stream()
                .map(mapper::toViewModel)
                .toList());
    }

    @Override
    public ResponseEntity<TimeslotPresetViewModel> getTimeslotPreset(final Long id) {
        return manageTimeslotPresetUseCase.getById(id)
                .map(mapper::toViewModel)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Override
    public ResponseEntity<TimeslotPresetViewModel> createTimeslotPreset(final TimeslotPresetRequest request) {
        final TimeslotPreset created = manageTimeslotPresetUseCase.create(mapper.toDomain(request));
        return ResponseEntity.created(location(created.id())).body(mapper.toViewModel(created));
    }

    @Override
    public ResponseEntity<TimeslotPresetViewModel> updateTimeslotPreset(final Long id,
                                                                        final TimeslotPresetRequest request) {
        return manageTimeslotPresetUseCase.update(id, mapper.toDomain(request))
                .map(mapper::toViewModel)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // ---- Talk presets ----------------------------------------------------

    @Override
    public ResponseEntity<Void> deleteTimeslotPreset(final Long id) {
        return manageTimeslotPresetUseCase.delete(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    @Override
    public ResponseEntity<List<TalkPresetViewModel>> getTalkPresets() {
        return ResponseEntity.ok(manageTalkPresetUseCase.getAll().stream()
                .map(mapper::toViewModel)
                .toList());
    }

    @Override
    public ResponseEntity<TalkPresetViewModel> getTalkPreset(final Long id) {
        return manageTalkPresetUseCase.getById(id)
                .map(mapper::toViewModel)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Override
    public ResponseEntity<TalkPresetViewModel> createTalkPreset(final TalkPresetRequest request) {
        final TalkPreset created = manageTalkPresetUseCase.create(mapper.toDomain(request));
        return ResponseEntity.created(location(created.id())).body(mapper.toViewModel(created));
    }

    @Override
    public ResponseEntity<TalkPresetViewModel> updateTalkPreset(final Long id, final TalkPresetRequest request) {
        return manageTalkPresetUseCase.update(id, mapper.toDomain(request))
                .map(mapper::toViewModel)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Override
    public ResponseEntity<Void> deleteTalkPreset(final Long id) {
        return manageTalkPresetUseCase.delete(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
