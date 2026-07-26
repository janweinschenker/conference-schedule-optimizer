package org.example.conference.domain;

/**
 * A snapshot of a Timefold score, exposed on the domain model to make a planning result explainable.
 *
 * @param hardScore the hard-constraint score (0 means all hard constraints are satisfied)
 * @param softScore the soft-constraint score (higher / closer to 0 is better)
 * @param feasible  true if no hard constraint is broken
 */
public record Score(int hardScore, int softScore, boolean feasible) {
}
