package org.example.conference.adapter.out.optimizer.solver;

import ai.timefold.solver.core.api.domain.variable.PlanningVariable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TalkAssignment")
class TalkAssignmentTest {

    @Test
    @DisplayName("timeslotVariable_shouldAllowUnassignedSoOverbookingSurfacesAsUnscheduledTalks")
    void timeslotVariable_shouldAllowUnassignedWhenOverbooked() throws NoSuchFieldException {
        // given
        final Field sut = TalkAssignment.class.getDeclaredField("timeslot");

        // when
        final PlanningVariable annotation = sut.getAnnotation(PlanningVariable.class);

        // then
        assertThat(annotation)
                .as("timeslot must be a @PlanningVariable")
                .isNotNull();
        assertThat(annotation.allowsUnassigned())
                .as("timeslot must allow unassigned so an over-booked talk can be left "
                        + "unscheduled instead of double-booking a slot")
                .isTrue();
    }
}
