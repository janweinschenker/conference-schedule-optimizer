package org.example.conference.adapter.out.planning;

import org.example.conference.adapter.out.planning.entity.PlanningSolutionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PlanningSolutionRepository extends JpaRepository<PlanningSolutionEntity, Long> {

    Optional<PlanningSolutionEntity> findTopByOrderByIdDesc();
}

