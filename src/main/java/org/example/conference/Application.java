package org.example.conference;

import org.example.conference.infrastructure.AsyncConfig;
import org.example.conference.infrastructure.JpaConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableAsync
@EnableScheduling
@Import(value = {JpaConfig.class, AsyncConfig.class})
public class Application {

    static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
