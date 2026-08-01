package org.example.conference.adapter.out.optimizer;

import ai.timefold.solver.core.api.score.buildin.hardmediumsoft.HardMediumSoftScore;
import ai.timefold.solver.core.api.score.stream.Constraint;
import ai.timefold.solver.core.api.score.stream.ConstraintMetaModel;
import ai.timefold.solver.core.api.solver.SolverFactory;
import ai.timefold.solver.core.impl.score.director.InnerScoreDirectorFactory;
import ai.timefold.solver.core.impl.score.stream.common.AbstractConstraintStreamScoreDirectorFactory;
import ai.timefold.solver.core.impl.solver.DefaultSolverFactory;
import lombok.extern.slf4j.Slf4j;
import org.example.conference.adapter.out.optimizer.solver.ConferenceConstraintProvider;
import org.example.conference.adapter.out.optimizer.solver.ConferenceSolution;
import org.example.conference.adapter.out.optimizer.solver.ConferenceSolverConfig;
import org.example.conference.application.port.out.ConstraintCatalogOutPort;
import org.example.conference.domain.ConstraintDescriptor;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;

/**
 * Derives the constraint catalogue from Timefold instead of from hand-written prose.
 *
 * <p>Two complementary sources of truth, both produced by the code that actually runs:
 * <ul>
 *     <li>the <em>constraint meta model</em>, which yields every constraint's name, group and the
 *     description declared via {@code asConstraintDescribed(...)} in
 *     {@link ConferenceConstraintProvider};</li>
 *     <li>the <em>constraint source code</em>, shipped as a classpath resource by the build, which
 *     is the exact implementation of how penalties are computed.</li>
 * </ul>
 *
 * <p>Reaching the meta model requires Timefold's implementation classes, as version 1.16 exposes no
 * public accessor for it. That is deliberately confined to this adapter, where Timefold is already
 * a permitted dependency; the rest of the application only sees {@link ConstraintDescriptor}.
 */
@Service
@Slf4j
@NullMarked
public class TimefoldConstraintCatalogOutAdapter implements ConstraintCatalogOutPort {

    private static final Comparator<ConstraintDescriptor> BY_SCORE_LEVEL =
            Comparator.comparingInt(descriptor -> scoreLevelRank(descriptor.type()));

    /**
     * Ranks a constraint group by its lexicographic score level so the catalogue always lists the
     * most important level first: HARD before MEDIUM before SOFT.
     */
    private static int scoreLevelRank(final String type) {
        if (ConferenceConstraintProvider.HARD.equals(type)) {
            return 0;
        }
        if (ConferenceConstraintProvider.MEDIUM.equals(type)) {
            return 1;
        }
        return 2;
    }

    private final List<ConstraintDescriptor> constraints;
    private final String constraintSource;

    public TimefoldConstraintCatalogOutAdapter(
            @Value("classpath:constraints/ConferenceConstraintProvider.java") final Resource source) {
        this.constraints = readConstraints();
        this.constraintSource = readSource(source);
    }

    private static List<ConstraintDescriptor> readConstraints() {
        final List<ConstraintDescriptor> descriptors = constraintMetaModel().getConstraints().stream()
                .map(TimefoldConstraintCatalogOutAdapter::toDescriptor)
                .sorted(BY_SCORE_LEVEL)
                .toList();
        log.info("Derived {} constraints from the Timefold constraint meta model", descriptors.size());
        return descriptors;
    }

    private static ConstraintMetaModel constraintMetaModel() {
        final SolverFactory<ConferenceSolution> solverFactory =
                SolverFactory.create(ConferenceSolverConfig.create());
        final InnerScoreDirectorFactory<ConferenceSolution, HardMediumSoftScore> scoreDirectorFactory =
                ((DefaultSolverFactory<ConferenceSolution>) solverFactory).getScoreDirectorFactory();
        return ((AbstractConstraintStreamScoreDirectorFactory<ConferenceSolution, HardMediumSoftScore>)
                scoreDirectorFactory).getConstraintMetaModel();
    }

    private static ConstraintDescriptor toDescriptor(final Constraint constraint) {
        final HardMediumSoftScore weight = constraint.getConstraintWeight();
        return new ConstraintDescriptor(
                constraint.getConstraintRef().constraintName(),
                constraint.getConstraintGroup(),
                normalize(constraint.getDescription()),
                weight == null ? null : weight.toString());
    }

    /**
     * Collapses the line breaks of the text block descriptions into a single readable line.
     */
    private static String normalize(final @Nullable String description) {
        return description == null ? "" : description.replaceAll("\\s+", " ").trim();
    }

    private static String readSource(final Resource source) {
        if (!source.exists()) {
            log.warn("Constraint source {} is not on the classpath; "
                    + "the source-based context will be omitted", source);
            return "";
        }
        try {
            final String content = source.getContentAsString(StandardCharsets.UTF_8);
            return StringUtils.hasText(content) ? content : "";
        } catch (final IOException e) {
            log.warn("Failed to read constraint source {}", source, e);
            return "";
        }
    }

    @Override
    public List<ConstraintDescriptor> listConstraints() {
        return constraints;
    }

    @Override
    public String getConstraintSource() {
        return constraintSource;
    }
}
