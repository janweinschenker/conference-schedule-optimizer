package org.example.conference.domain;

/**
 * The specific cause of a failed pin or unpin, so a caller (the MCP tool, and through it the GenAI
 * agent) can be told <em>why</em> the operation was declined instead of receiving a bare, opaque
 * empty result that surfaces to the agent as the literal string {@code "null"}.
 */
public enum PinFailureReason {

    /** No talk exists with the requested id. */
    TALK_NOT_FOUND,

    /** No timeslot exists with the requested id. */
    TIMESLOT_NOT_FOUND,

    /**
     * The talk and the timeslot do not belong to the same planning solution, so pinning the talk to
     * that slot is meaningless: the slot does not exist in the talk's own schedule. An orphaned row
     * on <em>either</em> side (a {@code null} {@code planning_solution_id}) counts as a mismatch too,
     * because membership cannot be established and two orphans are not "the same solution".
     */
    DIFFERENT_SOLUTIONS
}
