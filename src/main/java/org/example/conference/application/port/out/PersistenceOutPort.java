package org.example.conference.application.port.out;

import org.example.conference.domain.Talk;

import java.util.List;

public interface PersistenceOutPort {
    List<Talk> getAllByPlanningSolution(Long planningSolution);
}
