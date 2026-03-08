package org.mineopbot.ai.chat;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import org.jetbrains.annotations.NotNull;
import org.mineopbot.MineOpBot;
import org.mineopbot.ai.action.ActionManager;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * AI 聊天管理器。
 *
 * <p>负责管理 AI 聊天会话，包括历史记录管理和消息发送。
 * 系统提示词从资源文件加载。</p>
 *
 * <h2>资源文件位置</h2>
 * <p>系统提示词位于 {@code assets/mineopbot/prompt/system_prompt.md}</p>
 *
 * @author PYmili
 * @version 3.0
 */
public class AiChatManager {

    /** 系统提示词资源路径 */
    private static final String SYSTEM_PROMPT_PATH = "assets/mineopbot/prompt/system_prompt.md";

    /** 默认系统提示词（资源加载失败时使用） */
    private static final String DEFAULT_SYSTEM_PROMPT =
            "系统提示词加载失败，请你告知用户，暂时不回答用户的如何问题。";

    private final OpenAiStreamingChatModel chatModel;
    private final List<ChatMessage> history = new ArrayList<>();
    private final String sessionId;

    /**
     * 构造函数。
     *
     * @param chatModel AI 聊天模型
     * @param sessionId 会话 ID
     */
    public AiChatManager(OpenAiStreamingChatModel chatModel, String sessionId) {
        this.chatModel = chatModel;
        this.sessionId = sessionId;

        // 加载系统提示词
        String systemPrompt = loadSystemPrompt();

        // 写入操作列表
        String formattedPrompt = String.format(systemPrompt,
                ActionManager.getAllActionDescriptions());

        this.history.add(new SystemMessage(formattedPrompt));
    }

    /**
     * 从资源文件加载系统提示词。
     *
     * @return 系统提示词字符串
     */
    private String loadSystemPrompt() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(SYSTEM_PROMPT_PATH)) {
            if (is == null) {
                MineOpBot.LOGGER.warn("无法找到系统提示词资源文件: {}, 使用默认提示词", SYSTEM_PROMPT_PATH);
                return DEFAULT_SYSTEM_PROMPT;
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String content = reader.lines().collect(Collectors.joining("\n"));
                MineOpBot.LOGGER.info("成功加载系统提示词资源文件");
                return content;
            }
        } catch (IOException e) {
            MineOpBot.LOGGER.error("读取系统提示词资源文件失败", e);
            return DEFAULT_SYSTEM_PROMPT;
        }
    }

    /**
     * 发送聊天消息。
     *
     * @param message    用户消息
     * @param onToken    token 流式回调
     * @param onComplete 完成回调
     */
    public void chat(@NotNull String message, Consumer<String> onToken, Consumer<String> onComplete) {
        if (chatModel == null) {
            MineOpBot.LOGGER.error("聊天模型不存在！");
            return;
        }

        try {
            history.add(new UserMessage(message));
            chatModel.chat(history, new AiChatStreamingResponseHandler(onToken, onComplete, history));
        } catch (Exception e) {
            MineOpBot.LOGGER.error("发送聊天信息失败！{}", e.toString());
        }
    }

    /**
     * 清除聊天历史（保留系统提示词）。
     */
    public void clearHistory() {
        if (!history.isEmpty() && history.getFirst() instanceof SystemMessage system) {
            history.clear();
            history.add(system);
        } else {
            history.clear();
        }
    }

    /**
     * 获取历史记录大小。
     */
    public int getHistorySize() {
        return history.size();
    }

    /**
     * 获取历史记录副本。
     */
    public List<ChatMessage> getHistory() {
        return new ArrayList<>(history);
    }

    /**
     * 获取会话 ID。
     */
    public String getSessionId() {
        return sessionId;
    }
}