package org.mineopbot.command.handler.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.server.command.ServerCommandSource;
import org.mineopbot.MineOpBot;
import org.mineopbot.ai.config.AiConfig;
import org.mineopbot.ai.config.AiConfigManager;
import org.mineopbot.command.handler.AiReplyHandler;

import java.util.Collections;
import java.util.List;

import static org.mineopbot.command.handler.MessageHelper.sendError;
import static org.mineopbot.command.handler.MessageHelper.sendMessage;

/**
 * 状态命令处理器。
 *
 * <p>负责处理`/mineopbot status`命令，显示当前AI服务的配置状态信息。
 * 包括配置名称、模型名称、API密钥（脱敏）和基础URL等信息。</p>
 *
 * <h2>功能特性</h2>
 * <ul>
 *   <li>显示当前活动的AI配置</li>
 *   <li>API密钥脱敏显示（仅显示星号）</li>
 *   <li>美化格式化输出</li>
 * </ul>
 *
 * <h2>使用示例</h2>
 * <pre>{@code
 * // 在命令注册时引用
 * .then(CommandManager.literal("status")
 *         .executes(StatusHandler::execute)
 * )
 * }</pre>
 *
 * <h2>输出示例</h2>
 * <pre>{@code
 * ╔══════════════════════════════╗
 * ║	MineOpBot AI状态	║
 * ║	配置名: default	║
 * ║	模型名: glm-5	║
 * ║	密钥: ********	║
 * ║	基础URL: https://...	║
 * ╠══════════════════════════════╣
 * }</pre>
 *
 * @author PYmili
 * @version 1.0
 * @since 1.0
 * @see AiReplyHandler AI回复处理器
 * @see AiConfig AI配置类
 */
public class StatusCommandHandler {

    /**
     * 执行状态查询命令。
     *
     * <p>获取当前活动的AI配置并格式化显示。处理流程：</p>
     * <ol>
     *   <li>从{@link AiReplyHandler}获取配置管理器</li>
     *   <li>获取当前活动的配置</li>
     *   <li>验证配置有效性</li>
     *   <li>格式化并输出状态信息</li>
     * </ol>
     *
     * @param context 命令上下文，包含执行者信息
     * @return 命令执行状态码，成功返回{@link Command#SINGLE_SUCCESS}，
     *         配置为空返回0
     */
    public static int execute(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();

        // ========== 获取配置管理器和当前配置 ==========
        AiConfigManager manager = AiReplyHandler.getManager();
        AiConfig config = manager.getConfig();

        // ========== 验证配置有效性 ==========
        if (config == null) {
            MineOpBot.LOGGER.error("AI配置为空！");
            sendError(source, "AI配置为空！");
            return 0;
        }

        // ========== 脱敏处理API密钥 ==========
        // 使用星号替换所有密钥字符，保护敏感信息
        List<String> nCopies = Collections.nCopies(config.getApiKey().length(), "*");
        String maskedApiKey = String.join("", nCopies);

        // ========== 格式化输出状态信息 ==========
        sendMessage(source, "§6╔══════════════════════════════╗");
        sendMessage(source, "§6║                    \t§f§lMineOpBot §bAI状态§6\t");
        sendMessage(source, "§6║");
        sendMessage(source, "§6║ \b§f配置名: §b" + config.getName() + "§6");
        sendMessage(source, "§6║ \b§f模型名: §b" + config.getModelName() + "§6");
        sendMessage(source, "§6║ \b§f密钥: §b" + maskedApiKey + "§6");
        sendMessage(source, "§6║ \b§furl: §b" + config.getBaseUrl() + "§6");
        sendMessage(source, "§6╠══════════════════════════════╣");

        return Command.SINGLE_SUCCESS;
    }

}