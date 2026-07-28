package org.example.conference.domain;

/**
 * A user question about a planning solution.
 *
 * @param question           the natural-language question
 * @param planningSolutionId id of the planning solution to explain, or {@code null} to use the latest
 * @param conversationId     id of an ongoing multi-turn conversation, or {@code null} to start a new one
 */
public record ExplanationQuery(
        String question,
        Long planningSolutionId,
        String conversationId) {
}
