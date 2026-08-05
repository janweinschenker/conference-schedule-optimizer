package org.example.conference.infrastructure.ai;

import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Interceptor;
import okio.Buffer;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.http.okhttp.OpenAiHttpClientBuilderCustomizer;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Wires the {@link ChatClient} used to explain planning solutions.
 *
 * <p>Conversation memory is kept in-process (JVM-scoped, non-durable) which is sufficient for the
 * demo: each conversation accumulates its user questions and assistant answers, keyed by the
 * conversation id passed on every call. The solver constraints and the rendered solution are sent
 * as the system message on every turn and are therefore not part of the stored history.
 */
@Configuration
@Slf4j
public class ExplainerConfig {

    private static final int MAX_MESSAGES = 20;

    @Bean
    ApplicationRunner dump(Environment env, OpenAiChatModel model) {
        return args -> {
            final var jsonMapper = new JsonMapper();
            jsonMapper.registerModule(new JavaTimeModule());
            final var options = jsonMapper.writerWithDefaultPrettyPrinter().writeValueAsString(model.getOptions());

            log.debug("##### active profiles = {}", Arrays.toString(env.getActiveProfiles()));
            log.debug("##### default profiles = {}", Arrays.toString(env.getDefaultProfiles()));
            log.info("##### property = {}", env.getProperty("spring.ai.openai.chat.model"));
            log.debug("##### model = {}", options);
        };
    }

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

    @Bean
    public OpenAiHttpClientBuilderCustomizer explainOpenAiHttpClientBuilderCustomizer() {
        final Interceptor i = chain -> {
            final var jsonMapper = new JsonMapper();
            jsonMapper.registerModule(new JavaTimeModule());
            final var body = chain.request().body();
            if (body != null) {
                final var bufferedSink = new Buffer();
                body.writeTo(bufferedSink);
                log.debug("###########");
                log.debug("uri: {}", chain.request().url());
                log.info("{}", bufferedSink.readString(StandardCharsets.UTF_8));
                log.debug("###########");
            }
            return chain.proceed(chain.request());
        };
        return builder -> builder.interceptor(i);
    }
}
