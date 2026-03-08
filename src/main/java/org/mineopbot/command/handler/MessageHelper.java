package org.mineopbot.command.handler;

import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * 消息辅助工具类。
 *
 * <p>提供统一的消息发送方法，用于向命令源（玩家或控制台）
 * 发送各种格式的消息，包括普通消息、成功消息、错误消息、
 * 聊天消息和AI回复消息。</p>
 *
 * <h2>消息格式</h2>
 * <ul>
 *   <li>成功消息：绿色，带✔前缀</li>
 *   <li>错误消息：红色，带✘前缀</li>
 *   <li>聊天消息：显示玩家名称和消息内容</li>
 *   <li>AI回复：蓝色，带[MineOpBot]前缀</li>
 * </ul>
 *
 * @author PYmili
 * @version 1.0
 * @since 1.0
 */
public final class MessageHelper {

    /**
     * 私有构造函数，防止实例化。
     */
    private MessageHelper() {
        // 工具类，不允许实例化
    }

    /**
     * 发送基础消息到命令源。
     *
     * <p>将消息以指定格式发送到命令源（玩家或控制台）。
     * 使用{@link ServerCommandSource#sendFeedback}方法确保消息正确显示。</p>
     *
     * @param source         命令源，可以是玩家或服务器控制台
     * @param message        要发送的消息内容，支持Minecraft颜色代码
     * @param formatting     文本格式颜色，用于额外着色
     * @param broadcastToOps 是否将消息广播给在线管理员
     */
    public static void sendMessage(ServerCommandSource source, String message,
                                   Formatting formatting, boolean broadcastToOps) {
        MutableText text = Text.literal(message);

        // 只有当不是白色时才应用格式，避免覆盖消息中的颜色代码
        if (formatting != null && formatting != Formatting.WHITE) {
            text.formatted(formatting);
        }

        source.sendFeedback(() -> text, broadcastToOps);
    }

    public static void sendMessage(ServerCommandSource source, String message,
                                   boolean broadcastToOps) {
        sendMessage(source, message, null, broadcastToOps);
    }

    public static void sendMessage(ServerCommandSource source, String message) {
        sendMessage(source, message, null, false);
    }

    /**
     * 发送成功消息。
     *
     * <p>以绿色显示带有勾号前缀的成功提示消息。</p>
     *
     * @param source  命令源
     * @param message 消息内容（不含前缀）
     */
    public static void sendSuccess(ServerCommandSource source, String message) {
        sendMessage(source, "§a✔ " + message, Formatting.GREEN, false);
    }

    /**
     * 发送错误消息。
     *
     * <p>以红色显示带有叉号前缀的错误提示消息。</p>
     *
     * @param source  命令源
     * @param message 错误消息内容（不含前缀）
     */
    public static void sendError(ServerCommandSource source, String message) {
        sendMessage(source, "§c✘ " + message, Formatting.RED, false);
    }

    /**
     * 发送聊天消息。
     *
     * <p>以聊天格式显示玩家发送的消息，包含玩家名称。</p>
     *
     * @param source     命令源
     * @param playerName 玩家名称
     * @param message    消息内容
     */
    public static void sendChatMessage(ServerCommandSource source, String playerName, String message) {
        String formattedMessage = String.format("§7[§b%s§7] §f: %s", playerName, message);
        sendMessage(source, formattedMessage, Formatting.WHITE, false);
    }

    /**
     * 发送AI回复消息。
     *
     * <p>以蓝色显示带有[MineOpBot]前缀的AI回复消息。</p>
     *
     * @param source       命令源
     * @param aiResponse   AI回复内容
     */
    public static void sendAiResponse(ServerCommandSource source, String aiResponse) {
        sendMessage(source, "§b§l[MineOpBot]§r: §a" + aiResponse + "§r", false);
    }

}