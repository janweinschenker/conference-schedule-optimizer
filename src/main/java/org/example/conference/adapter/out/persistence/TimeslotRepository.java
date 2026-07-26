package org.example.conference.adapter.out.persistence;

import org.example.conference.adapter.out.persistence.entity.TimeslotEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TimeslotRepository extends JpaRepository<TimeslotEntity, Long> {
}
