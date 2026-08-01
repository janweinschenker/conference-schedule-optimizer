package org.example.conference.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ScenarioResult")
class ScenarioResultTest {

    private static ScenarioResult scenarioWith(final Score baseline, final Score scenario) {
        return new ScenarioResult(1L, "Timefold Solver 101", 7L, baseline, scenario);
    }

    @Test
    @DisplayName("improved should report a hard gain as better even when the soft score collapses")
    void improved_shouldPreferHardGainWhenSoftScoreWorsens() {
        // given a move that resolves a hard conflict at a large soft cost
        final ScenarioResult sut = scenarioWith(
                new Score(-1, 0, -100, false),
                new Score(0, 0, -5000, true));

        // when / then the solver ranks hard first, so this is an improvement
        assertThat(sut.improved()).isTrue();
    }

    @Test
    @DisplayName("improved should report a hard loss as worse even when the soft score improves")
    void improved_shouldRejectHardLossWhenSoftScoreImproves() {
        // given a move that buys soft score by breaking a hard constraint
        final ScenarioResult sut = scenarioWith(
                new Score(0, 0, -5000, true),
                new Score(-1, 0, 0, false));

        // when / then no soft gain redeems a hard violation
        assertThat(sut.improved()).isFalse();
    }

    @Test
    @DisplayName("improved should let the medium level decide when the hard scores are equal")
    void improved_shouldPreferMediumGainWhenHardScoresTie() {
        // given a move that schedules a previously dropped talk at a soft cost
        final ScenarioResult sut = scenarioWith(
                new Score(0, -105, -300, true),
                new Score(0, 0, -900, true));

        // when / then scheduling the talk outranks the packing loss
        assertThat(sut.improved()).isTrue();
    }

    @Test
    @DisplayName("improved should fall through to the soft level when hard and medium are equal")
    void improved_shouldCompareSoftWhenHardAndMediumTie() {
        // given a pure packing improvement
        final ScenarioResult sut = scenarioWith(
                new Score(0, -105, -400, true),
                new Score(0, -105, -369, true));

        // when / then
        assertThat(sut.improved()).isTrue();
    }

    @Test
    @DisplayName("improved should report an identical score as no improvement")
    void improved_shouldReturnFalseWhenScoresAreIdentical() {
        // given
        final Score same = new Score(0, -105, -369, true);
        final ScenarioResult sut = scenarioWith(same, same);

        // when / then
        assertThat(sut.improved()).isFalse();
    }

    @Test
    @DisplayName("deltas should report the per-level change between baseline and scenario")
    void deltas_shouldReportPerLevelChangeWhenScoresDiffer() {
        // given
        final ScenarioResult sut = scenarioWith(
                new Score(-1, -105, -400, false),
                new Score(0, -50, -420, true));

        // when / then
        assertThat(sut.hardDelta()).isEqualTo(1);
        assertThat(sut.mediumDelta()).isEqualTo(55);
        assertThat(sut.softDelta()).isEqualTo(-20);
    }
}
