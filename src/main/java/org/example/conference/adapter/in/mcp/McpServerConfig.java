package org.example.conference.adapter.in.mcp;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Publishes the {@link ConferenceMcpTools} {@code @Tool} methods to the MCP server so they appear in
 * the protocol's {@code tools/list} and can be invoked via {@code tools/call}. The Spring AI MCP
 * server starter picks up any {@link ToolCallbackProvider} bean and exposes it over the configured
 * transport (SSE, see {@code spring.ai.mcp.server} in application.yml).
 */
@Configuration
public class McpServerConfig {

    @Bean
    public ToolCallbackProvider conferenceToolCallbackProvider(final ConferenceMcpTools tools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(tools)
                .build();
    }
}
