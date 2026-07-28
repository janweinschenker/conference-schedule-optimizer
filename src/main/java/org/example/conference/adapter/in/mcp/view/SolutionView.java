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

    public record ScoreView(int hardScore, int softScore, boolean feasible) {
    }

    public record TimeslotView(
            Long id,
            String room,
            String start,
            String end,
            int seats,
            boolean beamerAvailable,
            boolean flipchartAvailable) {
    }

    public record TalkView(
            Long id,
            String title,
            String speaker,
            int favorites,
            boolean beamerRequired,
            boolean flipchartRequired,
            String pinnedTime,
            String pinnedRoom,
            Long assignedTimeslotId,
            String assignedRoom,
            String assignedStart) {
    }
}
