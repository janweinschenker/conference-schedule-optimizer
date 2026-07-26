package org.example.conference.adapter.out.preset.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.conference.infrastructure.persistence.BaseEntity;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalTime;

@Table(name = "timeslot_preset", schema = "conference")
@Entity
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TimeslotPresetEntity extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "timeslotPresetSeq")
    @SequenceGenerator(name = "timeslotPresetSeq", sequenceName = "conference.timeslot_preset_seq", allocationSize = 50)
    private Long id;

    private String room;

    @Column(name = "start_time")
    private LocalTime start;

    @Column(name = "end_time")
    private LocalTime end;

    private int seats;
    private boolean beamerAvailable;
    private boolean flipchartAvailable;
}
