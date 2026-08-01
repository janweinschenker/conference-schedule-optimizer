package org.example.conference.domain;

/**
 * A single constraint contribution to the score, used to explain why a talk was (or was not)
 * placed in a given timeslot.
 *
 * @param constraintName the human-readable name of the constraint (as defined in the solver)
 * @param hardScore      the hard-score impact of this match (negative = a broken hard constraint)
 * @param mediumScore    the medium-score impact of this match (negative = a talk left unscheduled)
 * @param softScore      the soft-score impact of this match (negative = a penalty, e.g. wasted seats)
 */
public record ConstraintMatch(String constraintName, int hardScore, int mediumScore, int softScore) {
}
