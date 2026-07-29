package org.example.conference.domain;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/**
 * A single solver constraint as declared in the constraint provider.
 *
 * <p>Instances are derived at runtime from Timefold's constraint meta model, so the catalogue can
 * never drift away from the rules the solver actually enforces.
 *
 * @param name        the constraint name, identical to the name in a score explanation
 * @param type        {@code HARD} (must never be violated) or {@code SOFT} (preference)
 * @param description what the constraint enforces and how its penalty scales
 * @param weight      the default constraint weight, or {@code null} if the solver does not expose one
 */
@NullMarked
public record ConstraintDescriptor(String name,
                                   String type,
                                   String description,
                                   @Nullable String weight) {
}
