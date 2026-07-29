package org.example.conference.application.port.out;

import org.example.conference.domain.ConstraintDescriptor;
import org.jspecify.annotations.NullMarked;

import java.util.List;

/**
 * Provides the catalogue of solver constraints, derived from the solver itself rather than from
 * hand-maintained prose.
 *
 * <p>This is the single source of truth for every consumer that has to reason or talk about the
 * rules: the GenAI explain prompt and the MCP tools. Adding, removing or re-describing a constraint
 * in the constraint provider therefore updates all of them at once.
 */
@NullMarked
public interface ConstraintCatalogOutPort {

    /**
     * @return all constraints the solver enforces, hard constraints before soft ones
     */
    List<ConstraintDescriptor> listConstraints();

    /**
     * @return the Java source of the constraint implementation, the ground truth for how penalties
     * are computed; empty if the source is not available on the classpath
     */
    String getConstraintSource();
}
