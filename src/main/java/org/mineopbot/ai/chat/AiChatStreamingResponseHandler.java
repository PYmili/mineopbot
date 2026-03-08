package org.mineopbot.ai.chat;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;

import java.util.List;
import java.util.function.Consumer;

public class AiChatStreamingResponseHandler implements StreamingChatResponseHandler {

    private final Consumer<String> onToken;

    private final Consumer<String> onComplete;

    private final List<ChatMessage> history;

    private final StringBuilder fullResponse = new StringBuilder();

    public AiChatStreamingResponseHandler(
            Consumer<String> onToken,
            Consumer<String> onComplete,
            List<ChatMessage> history) {
        this.onToken = onToken;
        this.onComplete = onComplete;
        this.history = history;
    }

    @Override
    public void onPartialResponse(String partialResponse) {
        onToken.accept(partialResponse);
        fullResponse.append(partialResponse);
    }

    @Override
    public void onCompleteResponse(ChatResponse completeResponse) {
        // 从响应中获取完整消息并添加到历史
        AiMessage aiMessage = completeResponse.aiMessage();
        history.add(aiMessage);
        onComplete.accept(fullResponse.toString());
    }

    @Override
    public void onError(Throwable error) {
        onComplete.accept("§c错误: " + error.getMessage());
    }
}
