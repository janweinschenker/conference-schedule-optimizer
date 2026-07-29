package org.example.conference.adapter.in.mcp.view;

/**
 * Describes a single solver constraint so an agent can explain or tune the optimization.
 *
 * <p>The content is derived at runtime from Timefold's constraint meta model, so it always mirrors
 * {@code ConferenceConstraintProvider} instead of being hand-maintained.
 *
 * @param name        the constraint name (matches the name used in the score explanation)
 * @param type        {@code HARD} (must never be violated) or {@code SOFT} (preference)
 * @param description a human-readable explanation of what the constraint enforces
 * @param weight      the default constraint weight, or {@code null} if the solver exposes none
 */
public record ConstraintView(String name, String type, String description, String weight) {
}
