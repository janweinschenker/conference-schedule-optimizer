package org.example.conference.adapter.out.explainer;

import lombok.extern.slf4j.Slf4j;
import org.example.conference.application.port.out.ConstraintCatalogOutPort;
import org.example.conference.application.port.out.ExplainerOutPort;
import org.example.conference.domain.ConstraintDescriptor;
import org.example.conference.domain.Explanation;
import org.example.conference.domain.PlanningSolution;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Outbound adapter that answers questions about a planning solution using a GenAI model via Spring AI.
 *
 * <p>The constraint catalogue, the constraint source code and the rendered solution are injected
 * into the system message on every turn. The constraint context is derived from the solver itself
 * (see {@link ConstraintCatalogOutPort}), so the prompt can never describe rules the solver does
 * not actually enforce; the running conversation (user questions + assistant answers) is kept by the
 * {@link org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor} configured on the
 * injected {@link ChatClient}, keyed by the conversation id.
 */
@Service
@Slf4j
public class SpringAiExplainerOutAdapter implements ExplainerOutPort {

    private static final String SOLUTION_PLACEHOLDER = "{solution}";
    private static final String CONSTRAINTS_PLACEHOLDER = "{constraints}";
    private static final String CONSTRAINT_SOURCE_PLACEHOLDER = "{constraintSource}";

    private final ChatClient chatClient;
    private final String systemPromptTemplate;

    public SpringAiExplainerOutAdapter(
            final ChatClient explainChatClient,
            final ConstraintCatalogOutPort constraintCatalogOutPort,
            @Value("classpath:prompts/explain-system.st") final Resource systemPrompt) {
        this.chatClient = explainChatClient;
        this.systemPromptTemplate = readToString(systemPrompt)
                .replace(CONSTRAINTS_PLACEHOLDER, renderConstraints(constraintCatalogOutPort))
                .replace(CONSTRAINT_SOURCE_PLACEHOLDER, renderConstraintSource(constraintCatalogOutPort));
    }

    private static String renderConstraints(final ConstraintCatalogOutPort constraintCatalogOutPort) {
        final List<ConstraintDescriptor> constraints = constraintCatalogOutPort.listConstraints();
        final StringBuilder rendered = new StringBuilder();
        int index = 1;
        for (final ConstraintDescriptor constraint : constraints) {
            rendered.append(index++)
                    .append(". [").append(constraint.type()).append("] \"")
                    .append(constraint.name()).append("\"");
            if (constraint.weight() != null) {
                rendered.append(" (weight ").append(constraint.weight()).append(")");
            }
            rendered.append(" - ").append(constraint.description()).append('\n');
        }
        return rendered.toString().stripTrailing();
    }

    private static String renderConstraintSource(final ConstraintCatalogOutPort constraintCatalogOutPort) {
        final String source = constraintCatalogOutPort.getConstraintSource();
        return StringUtils.hasText(source)
                ? "```java\n" + source.stripTrailing() + "\n```"
                : "(not available)";
    }

    private static String extractAnswer(final ChatResponse response) {
        if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
            return "";
        }
        return response.getResult().getOutput().getText();
    }

    private static String extractModel(final ChatResponse response) {
        if (response == null || response.getMetadata() == null) {
            return "unknown";
        }
        final String model = response.getMetadata().getModel();
        return StringUtils.hasText(model) ? model : "unknown";
    }

    private static String readToString(final Resource resource) {
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8);
        } catch (final IOException e) {
            throw new UncheckedIOException("Failed to read system prompt template", e);
        }
    }

    @Override
    public Explanation explain(final String question, final String conversationId,
                               final PlanningSolution solution) {
        final String resolvedConversationId = StringUtils.hasText(conversationId)
                ? conversationId
                : UUID.randomUUID().toString();
        final String systemMessage =
                systemPromptTemplate.replace(SOLUTION_PLACEHOLDER, PlanningSolutionRenderer.render(solution));

        log.info("Explaining planning solution {} in conversation {}", solution.getId(), resolvedConversationId);

        final ChatResponse response = chatClient.prompt()
                .system(systemMessage)
                .user(question)
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, resolvedConversationId))
                .call()
                .chatResponse();

        return new Explanation(
                extractAnswer(response),
                extractModel(response),
                solution.getId(),
                resolvedConversationId);
    }
}
