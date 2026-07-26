package org.example.conference.adapter.out.planning;

import org.example.conference.adapter.out.planning.entity.TimeslotEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TimeslotRepository extends JpaRepository<TimeslotEntity, Long> {
}
