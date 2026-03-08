package org.mineopbot.command.handler.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.mineopbot.MineOpBot;
import org.mineopbot.ai.chat.UserInformationMessage;
import org.mineopbot.ai.util.UserMessageCommandParser;
import org.mineopbot.command.handler.AiReplyHandler;
import org.mineopbot.command.handler.MessageHelper;

import java.util.UUID;

/**
 * Chat命令处理器。
 *
 * <p>负责处理玩家与AI的对话交互，包括消息解析、消息构建和调用AI回复。
 * 该类从{@link org.mineopbot.command.MineOpBotCommand}中分离出来，
 * 遵循单一职责原则，使命令注册和业务逻辑解耦。</p>
 *
 * <h2>架构设计</h2>
 * <pre>{@code
 * ChatCommandHandler (聊天命令处理)
 *         │
 *         ├── 消息解析与构建
 *         │
 *         └── AiReplyHandler (AI回复处理)
 *                 │
 *                 └── AiConfigService (配置管理)
 * }</pre>
 *
 * <h2>功能流程</h2>
 * <ol>
 *   <li>验证执行者是否为玩家</li>
 *   <li>获取并记录消息内容</li>
 *   <li>解析命令类型（如UIM模式）</li>
 *   <li>构建最终消息并发起AI对话</li>
 * </ol>
 *
 * @author PYmili
 * @version 1.0
 * @since 1.0
 * @see AiReplyHandler AI回复处理器
 */
public class ChatCommandHandler {

    // ==================== 命令执行方法 ====================

    /**
     * 执行聊天命令。
     *
     * <p>这是命令的入口方法，处理玩家与AI的完整对话流程。</p>
     *
     * @param context 命令上下文，包含执行者和参数信息
     * @return 命令执行状态码，成功返回1，非玩家执行返回0
     */
    public static int execute(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();

        // ========== 验证执行者 ==========
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            MessageHelper.sendError(source, "此命令只能由玩家执行");
            return 0;
        }

        // ========== 获取消息参数 ==========
        String message = StringArgumentType.getString(context, "message");
        String command = tryGetArgument(context, "command");

        // ========== 记录玩家信息 ==========
        String playerName = player.getName().getString();
        UUID playerId = player.getUuid();
        MineOpBot.LOGGER.info("[Chat] 玩家 {}: {}", playerName, message);

        // ========== 显示玩家消息 ==========
        MessageHelper.sendChatMessage(source, playerName, message);

        // ========== 显示思考中提示 ==========
        showThinkingIndicator(player);

        // ========== 解析并构建消息 ==========
        UserMessageCommandParser.CommandType commandType = resolveCommandType(message, command);
        String userMessage = buildUserMessage(player, message, commandType);

        MineOpBot.LOGGER.info("命令类型: {}, 消息: {}", commandType.name(), message);

        // ========== 发起AI对话 ==========
        AiReplyHandler.sendReply(source, playerId.toString(), userMessage);

        return 1;
    }

    // ==================== 参数处理方法 ====================

    /**
     * 安全获取命令参数值。
     *
     * <p>尝试从命令上下文中获取指定参数的值。
     * 如果参数不存在，返回{@code null}而非抛出异常。</p>
     *
     * @param context      命令上下文
     * @param argumentName 参数名称
     * @return 参数值，如果参数不存在则返回{@code null}
     */
    private static String tryGetArgument(CommandContext<ServerCommandSource> context, String argumentName) {
        try {
            return StringArgumentType.getString(context, argumentName);
        } catch (IllegalArgumentException e) {
            // 参数不存在时返回null
            return null;
        }
    }

    // ==================== UI提示方法 ====================

    /**
     * 显示思考中提示。
     *
     * <p>在玩家的Action Bar（快捷栏上方）显示"AI思考中"提示。</p>
     *
     * @param player 目标玩家
     */
    private static void showThinkingIndicator(ServerPlayerEntity player) {
        player.sendMessage(Text.of("§7AI 思考中..."), true);
    }

    // ==================== 消息解析与构建方法 ====================

    /**
     * 解析命令类型。
     *
     * <p>根据显式命令参数或消息内容确定消息的处理方式。</p>
     *
     * @param message 用户输入的消息内容
     * @param command 显式指定的命令参数，可为{@code null}
     * @return 解析出的命令类型枚举值
     */
    private static UserMessageCommandParser.CommandType resolveCommandType(String message, String command) {
        // 优先使用显式命令参数
        if (command != null) {
            return switch (command) {
                case "UIM" -> UserMessageCommandParser.CommandType.UIM;
                default -> UserMessageCommandParser.CommandType.UNKNOWN;
            };
        }

        // 从消息内容中自动解析
        UserMessageCommandParser.ParseResult parsed = UserMessageCommandParser.parse(message);
        MineOpBot.LOGGER.debug("消息解析结果: {}", parsed);

        return parsed.isValidCommand() ? parsed.type() : UserMessageCommandParser.CommandType.UNKNOWN;
    }

    /**
     * 构建用户消息内容。
     *
     * <p>根据命令类型将原始消息转换为AI可理解的格式。</p>
     *
     * @param player      发送消息的玩家实例
     * @param message     原始消息内容
     * @param commandType 命令类型
     * @return 构建后的消息内容
     */
    private static String buildUserMessage(ServerPlayerEntity player, String message,
                                           UserMessageCommandParser.CommandType commandType) {
        return switch (commandType) {
            // 用户信息模式：附加玩家的游戏状态信息
            case UIM -> UserInformationMessage.fromPlayer(player, message).toString();
            // 默认模式：直接使用原始消息
            case UNKNOWN -> message;
            // 未知类型：记录警告并使用原始消息
            default -> {
                MineOpBot.LOGGER.warn("未知命令类型: {}", commandType);
                yield message;
            }
        };
    }

}