package org.mineopbot.command.handler;

import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import org.mineopbot.MineOpBot;
import org.mineopbot.ai.action.*;
import org.mineopbot.ai.chat.AiChatManager;
import org.mineopbot.ai.config.AiConfigManager;
import org.mineopbot.ai.config.AiConfigStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.mineopbot.command.handler.MessageHelper.*;

/**
 * AI 回复处理器。
 *
 * <p>协调整个 AI 对话流程，作为命令层与 AI 模块之间的桥梁。</p>
 *
 * <h2>架构说明</h2>
 * <pre>{@code
 * AiReplyHandler (协调者)
 *         │
 *         ├── AiConfigStore (持久化)
 *         ├── AiConfigManager (模型管理)
 *         └── AiChatManager (会话管理，按sessionId缓存)
 * }</pre>
 *
 * <h2>处理流程</h2>
 * <ol>
 *   <li>初始化配置管理器</li>
 *   <li>获取或创建聊天会话</li>
 *   <li>发送消息给 AI</li>
 *   <li>处理 AI 响应（解析文本 + 执行操作）</li>
 *   <li>收集详细执行结果</li>
 *   <li>发送详细结果给 AI（支持递归调用）</li>
 * </ol>
 *
 * @author PYmili
 * @version 3.0
 * @since 1.0
 */
public final class AiReplyHandler {

    // ==================== 配置与会话管理 ====================

    /**
     * 配置存储实例。
     */
    private static AiConfigStore configStore;

    /**
     * 配置管理器实例。
     */
    private static AiConfigManager configManager;

    /**
     * 聊天会话缓存。
     * Key: sessionId, Value: AiChatManager实例
     */
    private static final Map<String, AiChatManager> sessions = new ConcurrentHashMap<>();

    private AiReplyHandler() {
    }

    // ==================== 主要方法 ====================

    /**
     * 发起 AI 对话。
     *
     * @param source    命令源
     * @param sessionId 会话ID
     * @param message   用户消息
     */
    public static void sendReply(ServerCommandSource source, String sessionId, String message) {
        sendReply(source, sessionId, message, null);
    }

    /**
     * 发起 AI 对话（指定配置）。
     *
     * <p>处理流程：</p>
     * <ol>
     *   <li>初始化配置管理器</li>
     *   <li>切换到指定配置（如有）</li>
     *   <li>获取或创建聊天会话</li>
     *   <li>发送消息给 AI</li>
     * </ol>
     *
     * @param source     命令源
     * @param sessionId  会话ID
     * @param message    用户消息
     * @param configName 配置名称，null使用当前配置
     */
    public static void sendReply(ServerCommandSource source, String sessionId, String message, String configName) {
        // 1. 初始化配置
        AiConfigManager manager = getManager();
        if (manager == null) {
            sendError(source, "§c请先配置 AI: /mineopbot config add");
            return;
        }

        // 切换配置
        if (configName != null && !configName.isEmpty()) {
            manager.switchConfig(configName);
        }

        // 检查模型
        if (manager.getModel() == null) {
            sendError(source, "§cAI 服务未初始化");
            return;
        }

        // 2. 获取或创建会话
        AiChatManager chat = sessions.computeIfAbsent(sessionId,
                id -> new AiChatManager(manager.getModel(), id));

        // 3. 发送消息给 AI
        try {
            ServerPlayerEntity player = source.getPlayer();

            chat.chat(message,
                    token -> {}, // 忽略 token 流式输出
                    response -> handleAiResponse(source, sessionId, player, response)
            );
        } catch (Exception e) {
            sendError(source, "§c对话失败: " + e.getMessage());
            MineOpBot.LOGGER.error("AI 对话异常", e);
        }
    }

    // ==================== 响应处理 ====================

    /**
     * 处理 AI 响应。
     *
     * <p>处理流程：</p>
     * <ol>
     *   <li>解析响应中的操作任务</li>
     *   <li>发送清理后的文本回复给玩家</li>
     *   <li>执行操作任务</li>
     * </ol>
     *
     * @param source    命令源
     * @param sessionId 会话ID
     * @param player    玩家
     * @param response  AI 响应
     */
    private static void handleAiResponse(ServerCommandSource source, String sessionId,
                                         ServerPlayerEntity player, String response) {
        // 解析 AI 响应（JSON 格式）
        ActionParser.ParseResult parseResult = ActionParser.parseFromResponse(response);

        // 发送 AI 回复消息给玩家
        if (!parseResult.message().isEmpty()) {
            sendAiResponse(source, parseResult.message());
        }

        // 执行操作
        if (parseResult.hasActions()) {
            executeActions(source, sessionId, player, parseResult.tasks());
        }
    }

    /**
     * 执行操作列表。
     *
     * <p>执行所有操作任务，收集简要结果和详细结果，然后发送给玩家和 AI。</p>
     *
     * @param source    命令源
     * @param sessionId 会话ID
     * @param player    玩家
     * @param tasks     操作任务列表
     */
    private static void executeActions(ServerCommandSource source, String sessionId,
                                       ServerPlayerEntity player, List<ActionParser.ActionTask> tasks) {
        // 收集执行结果
        List<String> successes = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        List<String> details = new ArrayList<>(); // 详细结果列表

        // 创建回调，收集简要结果和详细结果
        ActionCallback callback = ActionCallback.collect(successes, failures, details);

        // 依次执行操作
        for (ActionParser.ActionTask task : tasks) {
            ActionManager.execute(player, task.name(), task.params(), callback);
        }

        // 发送执行结果给玩家
        if (!successes.isEmpty() || !failures.isEmpty()) {
            sendMessage(source, "§7[操作结果]");
            successes.forEach(msg -> sendMessage(source, "  §a✓ " + msg));
            failures.forEach(msg -> sendMessage(source, "  §c✗ " + msg));

            // 发送详细结果给 AI（使用 sendReply 支持 AI 再次调用操作）
            sendFeedbackToAi(source, sessionId, successes, failures, details);
        }
    }

    /**
     * 发送执行结果给 AI。
     *
     * <p>将操作执行结果（包括详细结果）发送给 AI 进行判断。
     * 使用 sendReply 方法，支持 AI 根据结果再次调用操作（递归调用）。</p>
     *
     * <p>使用虚拟线程异步发送，避免阻塞当前响应。</p>
     *
     * @param source    命令源
     * @param sessionId 会话ID
     * @param successes 成功消息列表
     * @param failures  失败消息列表
     * @param details   详细结果列表
     */
    private static void sendFeedbackToAi(ServerCommandSource source, String sessionId,
                                         List<String> successes, List<String> failures,
                                         List<String> details) {
        // 构建反馈消息（包含详细结果）
        StringBuilder feedback = new StringBuilder("[系统反馈] 操作执行结果:\n");

        if (!successes.isEmpty()) {
            feedback.append("成功: ").append(String.join(", ", successes)).append("\n");
        }
        if (!failures.isEmpty()) {
            feedback.append("失败: ").append(String.join(", ", failures)).append("\n");
        }

        // 添加详细结果（这是 AI 真正需要的信息）
        if (!details.isEmpty()) {
            feedback.append("\n详细执行结果:\n");
            for (int i = 0; i < details.size(); i++) {
                feedback.append("--- 操作 ").append(i + 1).append(" ---\n");
                feedback.append(details.get(i)).append("\n");
            }
        }

        // 异步发送（使用虚拟线程）
        Thread.ofVirtual().start(() -> {
            try {
                // 使用 sendReply 发送反馈，支持 AI 再次调用操作
                sendReply(source, sessionId, feedback.toString());
            } catch (Exception e) {
                MineOpBot.LOGGER.error("发送 AI 反馈异常", e);
            }
        });
    }

    // ==================== 会话管理 ====================

    /**
     * 获取指定会话的聊天管理器。
     *
     * @param sessionId 会话ID
     * @return 聊天管理器，不存在返回 null
     */
    public static AiChatManager getChatManager(String sessionId) {
        return sessions.get(sessionId);
    }

    /**
     * 清除指定会话的历史记录。
     *
     * @param sessionId 会话ID
     * @return 清除成功返回 true，会话不存在返回 false
     */
    public static boolean clearSessionHistory(String sessionId) {
        AiChatManager chat = sessions.get(sessionId);
        if (chat != null) {
            chat.clearHistory();
            MineOpBot.LOGGER.info("已清除会话历史: {}", sessionId);
            return true;
        }
        return false;
    }

    /**
     * 移除指定会话。
     *
     * @param sessionId 会话ID
     * @return 移除成功返回 true
     */
    public static boolean removeSession(String sessionId) {
        AiChatManager removed = sessions.remove(sessionId);
        if (removed != null) {
            MineOpBot.LOGGER.info("已移除会话: {}", sessionId);
            return true;
        }
        return false;
    }

    /**
     * 清除所有会话。
     */
    public static void clearAllSessions() {
        sessions.clear();
        MineOpBot.LOGGER.info("已清除所有会话");
    }

    /**
     * 获取当前活跃会话数量。
     *
     * @return 会话数量
     */
    public static int getSessionCount() {
        return sessions.size();
    }

    // ==================== 配置管理 ====================

    /**
     * 获取配置管理器（懒加载）。
     *
     * <p>如果管理器不存在，会自动加载配置并尝试切换到默认配置。</p>
     *
     * @return 配置管理器实例，初始化失败返回 null
     */
    public static AiConfigManager getManager() {
        if (configManager != null) {
            return configManager;
        }

        // 初始化存储
        if (configStore == null) {
            configStore = new AiConfigStore();
            configStore.load();
        }

        // 初始化管理器
        configManager = new AiConfigManager(configStore);

        // 尝试加载默认配置
        if (!configManager.switchConfig("default")) {
            return null;
        }

        return configManager;
    }

    /**
     * 重置所有状态。
     *
     * <p>清除配置管理器和所有会话。</p>
     */
    public static void reset() {
        configStore = null;
        configManager = null;
        sessions.clear();
        MineOpBot.LOGGER.info("AI配置和所有会话已重置");
    }
}