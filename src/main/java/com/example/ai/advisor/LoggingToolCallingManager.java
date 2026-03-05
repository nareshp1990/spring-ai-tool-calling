package com.example.ai.advisor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.definition.ToolDefinition;

import java.util.List;

/**
 * A ToolCallingManager decorator that logs tool calls before and after execution.
 *
 * How it fits into Spring AI's architecture:
 *
 *   User Request
 *       ↓
 *   SimpleLoggerAdvisor (logs full request/response)
 *       ↓
 *   ToolCallAdvisor (manages the tool-calling loop)
 *       ↓                         ↑
 *   ChatModel.call()    LoggingToolCallingManager.executeToolCalls()
 *       ↓                         |
 *   Model requests tool ──────────┘
 *       → logs ">>> CALLING tool X with args"
 *       → delegate executes the actual @Tool method
 *       → logs "<<< RESULT from tool X: ..."
 *
 * Registered as a @Bean in AiConfig - automatically used by the framework.
 * No changes needed in controllers to get tool-level logging.
 */
public class LoggingToolCallingManager implements ToolCallingManager {

    private static final Logger log    = LoggerFactory.getLogger(LoggingToolCallingManager.class);
    private static final Marker TOOL   = MarkerFactory.getMarker("TOOL");

    private final ToolCallingManager delegate;

    public LoggingToolCallingManager(ToolCallingManager delegate) {
        this.delegate = delegate;
    }

    @Override
    public List<ToolDefinition> resolveToolDefinitions(ToolCallingChatOptions chatOptions) {
        return delegate.resolveToolDefinitions(chatOptions);
    }

    /**
     * Called every time the model requests tool execution.
     * In a multi-tool chain, this may be called multiple times per user request.
     */
    @Override
    public ToolExecutionResult executeToolCalls(Prompt prompt, ChatResponse chatResponse) {

        // ── BEFORE: log what the model wants to call ──────────────────────────
        List<AssistantMessage.ToolCall> toolCalls =
                chatResponse.getResult().getOutput().getToolCalls();

        log.info(TOOL, "┌──────────────────────────────────────────────────────");
        log.info(TOOL, "│  TOOL EXECUTION  ({} tool call(s) requested)", toolCalls.size());
        toolCalls.forEach(tc ->
                log.info(TOOL, "│  >>>  Tool  : {}",   tc.name())
        );
        toolCalls.forEach(tc ->
                log.info(TOOL, "│  >>>  Input : {}",   tc.arguments())
        );
        log.info(TOOL, "│------------------------------------------------------");

        long start = System.currentTimeMillis();

        // ── EXECUTE: delegate to the real ToolCallingManager ──────────────────
        ToolExecutionResult result = delegate.executeToolCalls(prompt, chatResponse);

        long elapsed = System.currentTimeMillis() - start;

        // ── AFTER: log the tool results from the updated conversation history ──
        result.conversationHistory().stream()
                .filter(m -> m instanceof ToolResponseMessage)
                .map(m -> (ToolResponseMessage) m)
                .flatMap(trm -> trm.getResponses().stream())
                .forEach(tr -> {
                    log.info(TOOL, "│  <<<  Tool   : {}", tr.name());
                    log.info(TOOL, "│  <<<  Result : {}", truncate(tr.responseData(), 500));
                });

        log.info(TOOL, "│  Execution time: {}ms", elapsed);
        log.info(TOOL, "└──────────────────────────────────────────────────────");

        return result;
    }

    private String truncate(String s, int max) {
        if (s == null) return "null";
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }
}
