package org.example.conference.adapter.out.persistence.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.util.ArrayList;
import java.util.List;

@Table(name = "planning_solution", schema = "conference")
@Entity
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PlanningSolutionEntity extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "planningSolutionSeq")
    @SequenceGenerator(name = "planningSolutionSeq", sequenceName = "conference.planning_solution_seq", allocationSize = 50)
    private Long id;

    @Builder.Default
    @OneToMany(mappedBy = "planningSolution", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TalkEntity> talks = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "planningSolution", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TimeslotEntity> timeslots = new ArrayList<>();
}
