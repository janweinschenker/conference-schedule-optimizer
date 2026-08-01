package org.example.conference.adapter.out.optimizer;

import org.example.conference.domain.ConstraintDescriptor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TimefoldConstraintCatalogOutAdapter")
class TimefoldConstraintCatalogOutAdapterTest {

    private final TimefoldConstraintCatalogOutAdapter sut = new TimefoldConstraintCatalogOutAdapter(
            new ClassPathResource("constraints/ConferenceConstraintProvider.java"));

    @Test
    @DisplayName("listConstraints_shouldReturnEveryConstraintTheSolverEnforces")
    void listConstraints_shouldReturnEveryConstraint() {
        // when
        final List<ConstraintDescriptor> constraints = sut.listConstraints();

        // then
        assertThat(constraints).extracting(ConstraintDescriptor::name)
                .containsExactlyInAnyOrder(
                        "Beamer required but not available",
                        "Flipchart required but not available",
                        "Room capacity exceeded",
                        "Two talks in the same timeslot",
                        "Speaker double-booked in overlapping timeslots",
                        "Talk not at its requested start time or room",
                        "Minimize wasted seats",
                        "Talk left unscheduled");
    }

    @Test
    @DisplayName("listConstraints_shouldListHardThenMediumThenSoftConstraints")
    void listConstraints_shouldOrderHardBeforeMediumBeforeSoft() {
        // when
        final List<ConstraintDescriptor> constraints = sut.listConstraints();

        // then
        assertThat(constraints).extracting(ConstraintDescriptor::type)
                .containsExactly("HARD", "HARD", "HARD", "HARD", "HARD", "HARD", "MEDIUM", "SOFT");
    }

    @Test
    @DisplayName("listConstraints_shouldDescribeEveryConstraintSoTheCatalogueCanNeverDrift")
    void listConstraints_shouldDescribeEveryConstraint() {
        // when
        final List<ConstraintDescriptor> constraints = sut.listConstraints();

        // then
        assertThat(constraints).allSatisfy(constraint ->
                assertThat(constraint.description())
                        .as("description of constraint '%s'", constraint.name())
                        .isNotBlank());
    }

    @Test
    @DisplayName("listConstraints_shouldCollapseTheTextBlockDescriptionsIntoASingleLine")
    void listConstraints_shouldNormalizeDescriptions() {
        // when
        final List<ConstraintDescriptor> constraints = sut.listConstraints();

        // then
        assertThat(constraints).allSatisfy(constraint ->
                assertThat(constraint.description()).doesNotContain("\n").doesNotContain("  "));
    }

    @Test
    @DisplayName("getConstraintSource_shouldReturnTheConstraintProviderSourceFromTheClasspath")
    void getConstraintSource_shouldReturnSource() {
        // when
        final String source = sut.getConstraintSource();

        // then
        assertThat(source)
                .contains("class ConferenceConstraintProvider")
                .contains("asConstraintDescribed")
                .contains("Speaker double-booked in overlapping timeslots");
    }

    @Test
    @DisplayName("getConstraintSource_shouldReturnEmptyWhenTheSourceIsNotOnTheClasspath")
    void getConstraintSource_shouldReturnEmptyWhenMissing() {
        // given
        final TimefoldConstraintCatalogOutAdapter adapter =
                new TimefoldConstraintCatalogOutAdapter(new ClassPathResource("constraints/does-not-exist.java"));

        // when
        final String source = adapter.getConstraintSource();

        // then
        assertThat(source).isEmpty();
    }
}
