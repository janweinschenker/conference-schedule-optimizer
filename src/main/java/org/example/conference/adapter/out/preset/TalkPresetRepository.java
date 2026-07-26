package org.example.conference.adapter.out.preset;

import org.example.conference.adapter.out.preset.entity.TalkPresetEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TalkPresetRepository extends JpaRepository<TalkPresetEntity, Long> {
}
