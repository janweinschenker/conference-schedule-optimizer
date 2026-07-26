package org.example.conference.adapter.out.preset;

import org.example.conference.adapter.out.preset.entity.TimeslotPresetEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TimeslotPresetRepository extends JpaRepository<TimeslotPresetEntity, Long> {
}
