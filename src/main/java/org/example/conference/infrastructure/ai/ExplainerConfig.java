package org.example.conference.infrastructure.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the {@link ChatClient} used to explain planning solutions.
 *
 * <p>Conversation memory is kept in-process (JVM-scoped, non-durable) which is sufficient for the
 * demo: each conversation accumulates its user questions and assistant answers, keyed by the
 * conversation id passed on every call. The solver constraints and the rendered solution are sent
 * as the system message on every turn and are therefore not part of the stored history.
 */
@Configuration
public class ExplainerConfig {

    private static final int MAX_MESSAGES = 20;

    @Bean
    public ChatMemory explainChatMemory() {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(MAX_MESSAGES)
                .build();
    }

    @Bean
    public ChatClient explainChatClient(final ChatClient.Builder builder, final ChatMemory explainChatMemory) {
        return builder
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(explainChatMemory).build())
                .build();
    }
}
