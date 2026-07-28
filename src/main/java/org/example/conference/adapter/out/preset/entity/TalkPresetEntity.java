package org.example.conference.adapter.out.preset.entity;

import jakarta.persistence.*;
import lombok.*;
import org.example.conference.infrastructure.persistence.BaseEntity;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Duration;
import java.time.LocalTime;

@Table(name = "talk_preset", schema = "conference")
@Entity
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TalkPresetEntity extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "talkPresetSeq")
    @SequenceGenerator(name = "talkPresetSeq", sequenceName = "conference.talk_preset_seq", allocationSize = 50)
    private Long id;

    private Duration duration;
    private String title;
    private String speaker;
    private boolean beamerRequired;
    private boolean flipchartRequired;
    private int favorites;
    private LocalTime timePreset;
    private String roomPreset;
}
