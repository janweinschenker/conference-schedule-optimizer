package org.example.conference.adapter.out.planning.mapper;

import org.example.conference.adapter.out.planning.entity.ConstraintMatchEntity;
import org.example.conference.adapter.out.planning.entity.PlanningSolutionEntity;
import org.example.conference.adapter.out.planning.entity.TalkEntity;
import org.example.conference.domain.ConstraintMatch;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.Score;
import org.example.conference.domain.Talk;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TalkEntityMapper")
class TalkEntityMapperTest {

    private final TalkEntityMapper sut = TalkEntityMapper.INSTANCE;

    @Test
    @DisplayName("toEntity should flatten the talk score and link constraint matches back to the talk")
    void toEntity_shouldFlattenScoreAndLinkConstraintMatchesWhenTalkSolved() {
        // given
        final Talk talk = new Talk(
                1L, Duration.ofMinutes(45), "Reactive Java", "Speaker 1",
                true, false, 40, null, null, null, null, null, null, null, null,
                new Score(0, 0, -30, true),
                List.of(new ConstraintMatch("Minimize wasted seats", 0, 0, -30)));

        // when
        final TalkEntity entity = sut.toEntity(talk);

        // then
        assertThat(entity.getHardScore()).isZero();
        assertThat(entity.getSoftScore()).isEqualTo(-30);
        assertThat(entity.getFeasible()).isTrue();
        assertThat(entity.getConstraintMatches()).singleElement()
                .satisfies(match -> {
                    assertThat(match.getConstraintName()).isEqualTo("Minimize wasted seats");
                    assertThat(match.getSoftScore()).isEqualTo(-30);
                    assertThat(match.getTalk()).isSameAs(entity);
                });
    }

    @Test
    @DisplayName("toDomain should rebuild the talk score and read a null medium column as zero")
    void toDomain_shouldRebuildScoreWhenEntityHasScoreColumns() {
        // given a row written before medium_score existed, so the column is null
        final TalkEntity entity = TalkEntity.builder()
                .id(1L)
                .title("Reactive Java")
                .hardScore(-1)
                .softScore(-30)
                .feasible(false)
                .constraintMatches(List.of(ConstraintMatchEntity.builder()
                        .constraintName("Room capacity exceeded")
                        .hardScore(-1)
                        .softScore(0)
                        .build()))
                .build();

        // when
        final Talk talk = sut.toDomain(entity);

        // then
        assertThat(talk.score()).isEqualTo(new Score(-1, 0, -30, false));
        assertThat(talk.constraintMatches()).singleElement()
                .isEqualTo(new ConstraintMatch("Room capacity exceeded", -1, 0, 0));
    }

    @Test
    @DisplayName("toDomain should map a null score to null when the entity has no score columns")
    void toDomain_shouldMapNullScoreWhenEntityUnsolved() {
        // given
        final TalkEntity entity = TalkEntity.builder().id(1L).title("Reactive Java").build();

        // when
        final Talk talk = sut.toDomain(entity);

        // then
        assertThat(talk.score()).isNull();
    }

    @Test
    @DisplayName("toEntity should flatten the solution score and link constraint matches back to the solution")
    void toEntity_shouldFlattenScoreAndLinkConstraintMatchesWhenSolutionSolved() {
        // given
        final PlanningSolution solution = new PlanningSolution(
                99L, List.of(), List.of(), null, null, null, null,
                new Score(0, 0, -160, true),
                List.of(new ConstraintMatch("Minimize wasted seats", 0, 0, -160)));

        // when
        final PlanningSolutionEntity entity = sut.toEntity(solution);

        // then
        assertThat(entity.getHardScore()).isZero();
        assertThat(entity.getSoftScore()).isEqualTo(-160);
        assertThat(entity.getFeasible()).isTrue();
        assertThat(entity.getConstraintMatches()).singleElement()
                .satisfies(match -> {
                    assertThat(match.getConstraintName()).isEqualTo("Minimize wasted seats");
                    assertThat(match.getPlanningSolution()).isSameAs(entity);
                });
    }
}
