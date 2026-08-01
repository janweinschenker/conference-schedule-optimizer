package org.example.conference.adapter.in.mcp.view;

import java.util.List;

/**
 * A cycle-free view of a planning solution for MCP tool responses.
 * <p>
 * The domain {@code PlanningSolution}/{@code Talk}/{@code Timeslot} carry bidirectional
 * back-references that would break JSON serialization; these views expose only the fields an
 * external agent needs to reason about the schedule.
 */
public record SolutionView(
        Long id,
        ScoreView score,
        List<TimeslotView> timeslots,
        List<TalkView> talks) {

    public record ScoreView(int hardScore, int mediumScore, int softScore, boolean feasible) {
    }

    /**
     * A bookable slot: a room at a given time. {@code timeslotId} is the handle an agent needs to
     * move a talk here via the {@code whatIfMove} tool.
     */
    public record TimeslotView(
            Long timeslotId,
            String room,
            String start,
            String end,
            int seats,
            boolean beamerAvailable,
            boolean flipchartAvailable) {
    }

    /**
     * A talk together with its assignment. Both {@code talkId} and {@code timeslotId} are exposed
     * explicitly because they identify the talk and its slot in every other tool call, and they let
     * a user cross-reference a row with the schedule UI.
     */
    public record TalkView(
            Long talkId,
            String title,
            String speaker,
            int favorites,
            boolean beamerRequired,
            boolean flipchartRequired,
            String pinnedTime,
            String pinnedRoom,
            Long timeslotId,
            String assignedRoom,
            String assignedStart) {
    }
}
