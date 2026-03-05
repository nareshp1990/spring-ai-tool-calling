package com.example.ai.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * Utility component to select the right ChatClient or ChatModel based on a provider string.
 * Use ?provider=openai (default) or ?provider=ollama in REST endpoints.
 */
@Component
public class ChatClientProvider {

    private final ChatClient openAiChatClient;
    private final ChatClient ollamaChatClient;
    private final OpenAiChatModel openAiChatModel;
    private final OllamaChatModel ollamaChatModel;

    public ChatClientProvider(
            @Qualifier("openAiChatClient") ChatClient openAiChatClient,
            @Qualifier("ollamaChatClient") ChatClient ollamaChatClient,
            OpenAiChatModel openAiChatModel,
            OllamaChatModel ollamaChatModel) {
        this.openAiChatClient = openAiChatClient;
        this.ollamaChatClient = ollamaChatClient;
        this.openAiChatModel = openAiChatModel;
        this.ollamaChatModel = ollamaChatModel;
    }

    public ChatClient getClient(String provider) {
        return "ollama".equalsIgnoreCase(provider) ? ollamaChatClient : openAiChatClient;
    }

    public ChatModel getModel(String provider) {
        return "ollama".equalsIgnoreCase(provider) ? ollamaChatModel : openAiChatModel;
    }
}