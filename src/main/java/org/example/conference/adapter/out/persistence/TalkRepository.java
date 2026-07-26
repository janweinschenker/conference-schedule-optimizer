package org.example.conference.adapter.out.persistence;

import org.example.conference.adapter.out.persistence.entity.TalkEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TalkRepository extends JpaRepository<TalkEntity, Long> {

    List<TalkEntity> findAllByPlanningSolutionId(Long planningSolutionId);
}
