package org.example.conference.domain;

/**
 * A snapshot of a Timefold score, exposed on the domain model to make a planning result explainable.
 *
 * <p>The score has three lexicographic levels, from most to least important; a level is only ever
 * traded off once every more-important level is as good as it can be:
 * <ul>
 *     <li><b>hard</b> &ndash; physically impossible situations (a talk in a room without the
 *     required equipment, two talks in one timeslot, a speaker double-booked, a talk placed at
 *     the wrong requested start time or in the wrong requested room). {@code 0} means the
 *     schedule is feasible.</li>
 *     <li><b>medium</b> &ndash; talks left unscheduled. Because this level outranks the soft level,
 *     the solver will never drop a talk that could still be placed just to tidy up room sizes; a
 *     talk is only ever unscheduled when the conference is genuinely over-booked, and then the
 *     least-wanted talk (fewest favorites) is the one cut.</li>
 *     <li><b>soft</b> &ndash; remaining preferences, currently minimizing wasted seats. Optimized
 *     only after every talk that can be scheduled has been.</li>
 * </ul>
 *
 * @param hardScore   the hard-constraint score (0 means all hard constraints are satisfied)
 * @param mediumScore the medium-constraint score (0 means no schedulable talk was left unscheduled)
 * @param softScore   the soft-constraint score (higher / closer to 0 is better)
 * @param feasible    true if no hard constraint is broken
 */
public record Score(int hardScore, int mediumScore, int softScore, boolean feasible) {
}
