package org.example.conference.infrastructure;

import org.example.conference.adapter.in.mcp.view.ConstraintView;
import org.example.conference.adapter.in.mcp.view.ScenarioView;
import org.example.conference.adapter.in.mcp.view.SolutionView;
import org.example.conference.adapter.out.optimizer.solver.ConferenceConstraintProvider;
import org.example.conference.adapter.out.optimizer.solver.ConferenceSolution;
import org.example.conference.adapter.out.optimizer.solver.SolverTimeslot;
import org.example.conference.adapter.out.optimizer.solver.TalkAssignment;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.aot.hint.TypeReference;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;
import org.springframework.http.client.ClientHttpRequestInterceptor;

import java.nio.charset.StandardCharsets;

@Configuration
@ImportRuntimeHints({NativeConfiguration.TimefoldRuntimeHints.class, NativeConfiguration.ResourcesRegistrar.class})
public class NativeConfiguration {

    public static final String SPRING_WEB_PROVIDER = "org.springdoc.core.providers.SpringWebProvider$$SpringCGLIB$$0";
    public static final String FACTORY_DATA = "CGLIB$FACTORY_DATA";
    public static final String CALLBACK_FILTER = "CGLIB$CALLBACK_FILTER";
    public static final String PROMPTS = "prompts/**/*";
    public static final String CONSTRAINT_SOURCE = "constraints/ConferenceConstraintProvider.java";

    @Bean
    ClientHttpRequestInterceptor interceptor() {
        return (request, body, execution) -> {
            System.out.println(new String(body, StandardCharsets.UTF_8));
            return execution.execute(request, body);
        };
    }

    static class ResourcesRegistrar implements RuntimeHintsRegistrar {

        @Override
        public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
            hints.resources()
                    .registerPattern(PROMPTS)
                    .registerPattern(CONSTRAINT_SOURCE);
            hints.reflection().registerType(TypeReference.of(SPRING_WEB_PROVIDER),
                    builder -> builder.withField(FACTORY_DATA));

            hints.reflection().registerType(TypeReference.of(SPRING_WEB_PROVIDER),
                    builder -> builder.withField(CALLBACK_FILTER));

            hints.reflection().registerType(TypeReference.of(SPRING_WEB_PROVIDER),
                    builder -> builder.withMembers(MemberCategory.INVOKE_DECLARED_METHODS));

            hints.reflection().registerType(
                    OpenAiChatOptions.class,
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.ACCESS_DECLARED_FIELDS,
                    MemberCategory.INVOKE_DECLARED_METHODS
            );

            hints.reflection().registerType(
                    OpenAiChatModel.class,
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.ACCESS_DECLARED_FIELDS,
                    MemberCategory.INVOKE_DECLARED_METHODS
            );
        }

    }

    static class TimefoldRuntimeHints implements RuntimeHintsRegistrar {

        @Override
        public void registerHints(RuntimeHints hints, ClassLoader classLoader) {

            hints.reflection().registerType(
                    SolutionView.ScoreView.class,
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.ACCESS_DECLARED_FIELDS,
                    MemberCategory.INVOKE_DECLARED_METHODS);

            hints.reflection().registerType(
                    SolutionView.TimeslotView.class,
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.ACCESS_DECLARED_FIELDS,
                    MemberCategory.INVOKE_DECLARED_METHODS);

            hints.reflection().registerType(
                    SolutionView.TalkView.class,
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.ACCESS_DECLARED_FIELDS,
                    MemberCategory.INVOKE_DECLARED_METHODS);

            hints.reflection().registerType(
                    SolutionView.class,
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.ACCESS_DECLARED_FIELDS,
                    MemberCategory.INVOKE_DECLARED_METHODS);

            hints.reflection().registerType(
                    ConstraintView.class,
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.ACCESS_DECLARED_FIELDS,
                    MemberCategory.INVOKE_DECLARED_METHODS);

            hints.reflection().registerType(
                    ScenarioView.class,
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.ACCESS_DECLARED_FIELDS,
                    MemberCategory.INVOKE_DECLARED_METHODS);

            hints.reflection().registerType(
                    ConferenceSolution.class,
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.ACCESS_DECLARED_FIELDS,
                    MemberCategory.INVOKE_DECLARED_METHODS);

            hints.reflection().registerType(
                    TalkAssignment.class,
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.ACCESS_DECLARED_FIELDS,
                    MemberCategory.INVOKE_DECLARED_METHODS);

            hints.reflection().registerType(
                    SolverTimeslot.class,
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.ACCESS_DECLARED_FIELDS,
                    MemberCategory.INVOKE_DECLARED_METHODS);

            hints.reflection().registerType(
                    ConferenceConstraintProvider.class,
                    MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.ACCESS_DECLARED_FIELDS,
                    MemberCategory.INVOKE_DECLARED_METHODS);
        }
    }
}

