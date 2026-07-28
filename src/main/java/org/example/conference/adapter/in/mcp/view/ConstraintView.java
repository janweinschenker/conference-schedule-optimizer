package org.example.conference.adapter.in.mcp.view;

/**
 * Describes a single solver constraint so an agent can explain or tune the optimization.
 * The descriptions are hand-maintained to mirror {@code ConferenceConstraintProvider}.
 *
 * @param name        the constraint name (matches the name used in the score explanation)
 * @param type        {@code HARD} (must never be violated) or {@code SOFT} (preference)
 * @param description a human-readable explanation of what the constraint enforces
 */
public record ConstraintView(String name, String type, String description) {
}
