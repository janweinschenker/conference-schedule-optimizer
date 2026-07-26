package org.example.conference.adapter.out.persistence.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Duration;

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
    private long id;
    private Duration duration;
    private String title;
    private String speaker;
    private boolean beamerRequired;
    private boolean flipchartRequired;
    private int favorites;

    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "timeslot_id", unique = true)
    private TimeslotEntity timeslot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "planning_solution_id")
    private PlanningSolutionEntity planningSolution;
}
