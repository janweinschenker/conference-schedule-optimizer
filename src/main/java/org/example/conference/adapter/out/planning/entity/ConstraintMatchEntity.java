package org.example.conference.adapter.out.planning.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.conference.infrastructure.persistence.BaseEntity;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * A single constraint contribution to the score, persisted to make a planning result explainable.
 * <p>
 * A match row belongs to a {@link TalkEntity} (per-talk indictment) and/or a
 * {@link PlanningSolutionEntity} (per-constraint total); both foreign keys are nullable.
 */
@Table(name = "constraint_match", schema = "conference")
@Entity
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ConstraintMatchEntity extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "constraintMatchSeq")
    @SequenceGenerator(name = "constraintMatchSeq", sequenceName = "conference.constraint_match_seq", allocationSize = 50)
    private Long id;

    private String constraintName;
    private int hardScore;
    private int mediumScore;
    private int softScore;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "talk_id")
    private TalkEntity talk;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "planning_solution_id")
    private PlanningSolutionEntity planningSolution;
}
