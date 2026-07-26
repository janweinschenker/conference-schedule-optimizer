package org.example.conference;

import org.example.conference.infrastructure.JpaConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import(value = {JpaConfig.class})
public class Application {

    static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
