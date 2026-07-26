package org.example.conference.adapter.out.planning.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.conference.infrastructure.persistence.BaseEntity;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalTime;

@Table(name = "timeslot", schema = "conference")
@Entity
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TimeslotEntity extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "timeslotSeq")
    @SequenceGenerator(name = "timeslotSeq", sequenceName = "conference.timeslot_seq", allocationSize = 50)
    Long id;
    String room;
    @Column(name = "start_time")
    LocalTime start;
    @Column(name = "end_time")
    LocalTime end;
    int seats;

    @OneToOne(mappedBy = "timeslot")
    TalkEntity talk;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "planning_solution_id")
    PlanningSolutionEntity planningSolution;

    boolean beamerAvailable;
    boolean flipchartAvailable;
}
