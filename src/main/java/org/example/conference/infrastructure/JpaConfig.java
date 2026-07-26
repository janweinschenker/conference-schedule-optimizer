package org.example.conference.infrastructure;

import lombok.extern.slf4j.Slf4j;
import org.example.conference.adapter.out.planning.TalkRepository;
import org.example.conference.adapter.out.planning.TimeslotRepository;
import org.example.conference.adapter.out.preset.TalkPresetRepository;
import org.example.conference.adapter.out.preset.TimeslotPresetRepository;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.annotation.Configurable;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configurable
@Configuration
@EnableJpaRepositories(
        basePackageClasses = {TalkRepository.class, TimeslotRepository.class, TimeslotPresetRepository.class, TalkPresetRepository.class})
@EnableJpaAuditing(modifyOnCreate = true)
@Slf4j
@NullMarked
public class JpaConfig {
}
