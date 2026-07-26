package org.example.conference.infrastructure;

import lombok.extern.slf4j.Slf4j;
import org.example.conference.adapter.out.persistence.TalkRepository;
import org.example.conference.adapter.out.persistence.TimeslotRepository;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.annotation.Configurable;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configurable
@Configuration
@EnableJpaRepositories(
        basePackageClasses = {TalkRepository.class, TimeslotRepository.class})
@EnableJpaAuditing(modifyOnCreate = true)
@Slf4j
@NullMarked
public class JpaConfig {
}
