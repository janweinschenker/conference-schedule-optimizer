package org.example.conference.adapter.out.planning.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.conference.infrastructure.persistence.BaseEntity;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Table(name = "talk", schema = "conference")
@Entity
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TalkEntity extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "talkSeq")
    @SequenceGenerator(name = "talkSeq", sequenceName = "conference.talk_seq", allocationSize = 50)
    private Long id;
    private Duration duration;
    private String title;
    private String speaker;
    private boolean beamerRequired;
    private boolean flipchartRequired;
    private int favorites;
    private LocalTime timePreset;
    private String roomPreset;

    private Integer hardScore;
    private Integer mediumScore;
    private Integer softScore;
    private Boolean feasible;

    @ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "timeslot_id")
    private TimeslotEntity timeslot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "planning_solution_id")
    private PlanningSolutionEntity planningSolution;

    @Builder.Default
    @OneToMany(mappedBy = "talk", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ConstraintMatchEntity> constraintMatches = new ArrayList<>();
}
