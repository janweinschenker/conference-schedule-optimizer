package org.example.conference.adapter.out.optimizer.solver;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalTime;

/**
 * Timefold problem fact representing a bookable room + time interval.
 * <p>
 * This is the value range for the {@link TalkAssignment} planning variable. It is a solver-local
 * class on purpose: the framework-free domain {@code Timeslot} record is mapped to it in the adapter.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SolverTimeslot {

    private long id;
    private String room;
    private LocalTime start;
    private LocalTime end;
    private int seats;
    private boolean beamerAvailable;
    private boolean flipchartAvailable;
}
