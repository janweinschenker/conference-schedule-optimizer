package org.example.conference.adapter.out.persistence;

import org.example.conference.adapter.out.persistence.entity.PlanningSolutionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PlanningSolutionRepository extends JpaRepository<PlanningSolutionEntity, Long> {
}

