package org.example.conference.adapter.in.mcp.mapper;

import org.example.conference.adapter.in.mcp.view.ConstraintView;
import org.example.conference.adapter.in.mcp.view.ScenarioView;
import org.example.conference.adapter.in.mcp.view.SolutionView;
import org.example.conference.domain.ConstraintDescriptor;
import org.example.conference.domain.PlanningSolution;
import org.example.conference.domain.ScenarioResult;
import org.example.conference.domain.Score;
import org.example.conference.domain.Talk;
import org.example.conference.domain.Timeslot;

import java.util.List;

/**
 * Maps domain planning types to the cycle-free MCP view records. Lives in the inbound adapter, per
 * the hexagonal rule that mapping happens only in adapters.
 */
public final class McpViewMapper {

    private McpViewMapper() {
    }

    public static SolutionView toView(final PlanningSolution solution) {
        return new SolutionView(
                solution.getId(),
                toScoreView(solution.getScore()),
                nullSafe(solution.getTimeslots()).stream().map(McpViewMapper::toTimeslotView).toList(),
                nullSafe(solution.getTalks()).stream().map(McpViewMapper::toTalkView).toList());
    }

    public static ConstraintView toView(final ConstraintDescriptor descriptor) {
        return new ConstraintView(
                descriptor.name(),
                descriptor.type(),
                descriptor.description(),
                descriptor.weight());
    }

    public static ScenarioView toView(final ScenarioResult result) {
        return new ScenarioView(
                result.talkId(),
                result.talkTitle(),
                result.targetTimeslotId(),
                toScoreView(result.baseline()),
                toScoreView(result.scenario()),
                result.hardDelta(),
                result.mediumDelta(),
                result.softDelta(),
                result.improved());
    }

    private static SolutionView.TimeslotView toTimeslotView(final Timeslot timeslot) {
        return new SolutionView.TimeslotView(
                timeslot.id(),
                timeslot.room(),
                toText(timeslot.start()),
                toText(timeslot.end()),
                timeslot.seats(),
                timeslot.beamerAvailable(),
                timeslot.flipchartAvailable());
    }

    private static SolutionView.TalkView toTalkView(final Talk talk) {
        final Timeslot assigned = talk.timeslot();
        return new SolutionView.TalkView(
                talk.id(),
                talk.title(),
                talk.speaker(),
                talk.favorites(),
                talk.beamerRequired(),
                talk.flipchartRequired(),
                toText(talk.timePreset()),
                talk.roomPreset(),
                assigned == null ? null : assigned.id(),
                assigned == null ? null : assigned.room(),
                assigned == null ? null : toText(assigned.start()));
    }

    private static SolutionView.ScoreView toScoreView(final Score score) {
        if (score == null) {
            return null;
        }
        return new SolutionView.ScoreView(score.hardScore(), score.mediumScore(),
                score.softScore(), score.feasible());
    }

    private static String toText(final Object value) {
        return value == null ? null : value.toString();
    }

    private static <T> List<T> nullSafe(final List<T> list) {
        return list == null ? List.of() : list;
    }
}
