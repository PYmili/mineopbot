package org.mineopbot.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.util.Formatting;
import org.mineopbot.command.handler.command.ChatCommandHandler;
import org.mineopbot.command.handler.MessageHelper;
import org.mineopbot.command.handler.command.ConfigCommandHandler;
import org.mineopbot.command.handler.command.StatusCommandHandler;

/**
 * `/mineopbot`命令处理器。
 *
 * <p>该类负责注册MineOpBot模组的所有命令，作为命令系统的入口点。
 * 使用Brigadier命令系统实现命令解析和分发。具体的业务逻辑
 * 委托给各个专门的处理器处理，遵循单一职责原则。</p>
 *
 * <h2>命令结构</h2>
 * <pre>{@code
 * /mineopbot                    - 显示帮助信息
 * /mineopbot help               - 显示帮助信息
 * /mineopbot chat <消息>        - 与AI助手对话
 * /mineopbot chat <消息> UIM    - 使用用户信息模式对话
 * }</pre>
 *
 * <h2>架构说明</h2>
 * <p>命令处理器采用分层架构：</p>
 * <ul>
 *   <li>{@code MineOpBotCommand} - 命令注册和分发</li>
 *   <li>{@link ChatCommandHandler} - 聊天命令业务逻辑</li>
 *   <li>{@link MessageHelper} - 消息发送工具</li>
 * </ul>
 *
 * <h2>使用示例</h2>
 * <pre>{@code
 * // 在Mod初始化时注册命令
 * CommandRegistrationCallback.EVENT.register(MineOpBotCommand::register);
 * }</pre>
 *
 * @author PYmili
 * @version 1.0
 * @see ChatCommandHandler 聊天命令处理器
 * @see MessageHelper 消息辅助工具
 * @since 1.0
 */
public class MineOpBotCommand {

    /**
     * 注册命令到调度器。
     *
     * <p>将`/mineopbot`命令及其所有子命令注册到Brigadier命令调度器。
     * 此方法应在模组初始化阶段通过{@code CommandRegistrationCallback}调用。</p>
     *
     * <h3>命令树结构</h3>
     * <pre>{@code
     * mineopbot
     *   ├── (无参数)        -> executeHelp
     *   └── chat
     *        └── message (string)
     *             ├── (无参数)     -> ChatCommandHandler.execute
     *             └── command (word)
     *                  └── (无参数) -> ChatCommandHandler.execute
     * }</pre>
     *
     * @param dispatcher     命令调度器，用于注册命令
     * @param registryAccess 命令注册表访问权限
     * @param environment    命令注册环境（服务端/客户端/集成服务端）
     */
    public static void register(
            CommandDispatcher<ServerCommandSource> dispatcher,
            CommandRegistryAccess registryAccess,
            CommandManager.RegistrationEnvironment environment) {

        dispatcher.register(
                CommandManager.literal("mineopbot")
                        // 权限检查（当前已注释，允许所有玩家使用）
                        // .requires(source -> source.hasPermissionLevel(2))
                        .executes(MineOpBotCommand::executeHelp)
                        // chat子命令 - 与AI对话（委托给ChatCommandHandler处理）
                        .then(CommandManager.literal("chat")
                                .then(CommandManager.argument("message", StringArgumentType.string())
                                        .executes(ChatCommandHandler::execute)
                                        // 可选的命令参数，用于指定消息处理模式
                                        .then(CommandManager.argument("command", StringArgumentType.word())
                                                .executes(ChatCommandHandler::execute))))
                        // status子命令 - 查看当前ai的状态
                        .then(CommandManager.literal("status")
                                .executes(StatusCommandHandler::execute))
                        // config子命令 - AI的配置
                        .then(CommandManager.literal("config")
                                // 查看所有配置
                                .then(CommandManager.literal("list")
                                        .executes(ConfigCommandHandler::configListExecutes))

                                // 添加配置
                                // config add <name> <apiKey> <baseUrl> <model>
                                .then(CommandManager.literal("add")
                                        .then(CommandManager.argument("configName", StringArgumentType.string())
                                                .then(CommandManager.argument("apiKey", StringArgumentType.string())
                                                        .then(CommandManager.argument("baseUrl", StringArgumentType.string())
                                                                .then(CommandManager.argument("modelName", StringArgumentType.string())
                                                                        .executes(ConfigCommandHandler::configAddExecutes))))))

                                // 删除配置
                                .then(CommandManager.literal("remove")
                                        .then(CommandManager
                                                .argument("removedConfigName", StringArgumentType.greedyString())
                                                .executes(ConfigCommandHandler::configRemoveExecutes)))

                                // 切换指定配置
                                .then(CommandManager.literal("switch")
                                        .then(CommandManager
                                                .argument("switchConfigName", StringArgumentType.greedyString())
                                                .executes(ConfigCommandHandler::configSwitchExecutes)))
                        )
        );
    }

    /**
     * 执行帮助命令。
     *
     * <p>显示MineOpBot的帮助信息，包括所有可用命令及其用法说明。
     * 使用装饰性边框美化输出效果。</p>
     *
     * @param context 命令上下文，包含执行者和参数信息
     * @return 命令执行状态码，{@link Command#SINGLE_SUCCESS}表示成功
     */
    private static int executeHelp(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();

        // 输出帮助信息框架
        MessageHelper.sendMessage(source, "§6╔══════════════════════════════╗");
        MessageHelper.sendMessage(source, "§6║                  \t§f§lMineOpBot §b帮助中心§6\t");
        MessageHelper.sendMessage(source, "§6║");

        // 命令列表
        MessageHelper.sendMessage(source, "§6║ \r§f/mineopbot status§7 - 查看状态§6");
        MessageHelper.sendMessage(source, "§6║ \r§f/mineopbot chat <消息> <命令>§7 - 与AI助手聊天 §6");
        MessageHelper.sendMessage(source, "§6║ \r§f/mineopbot status§7 - 查看当前ai的状态 §6");
        MessageHelper.sendMessage(source, "§6║ \r§f/mineopbot config [list,add,switch]§7 - AI的配置 §6");

        MessageHelper.sendMessage(source, "§6╚══════════════════════════════╝");
        MessageHelper.sendMessage(source, "");

        // 使用提示
        MessageHelper.sendMessage(source, "§b💡 提示: §7使用 §f/mineopbot chat <消息> §7开始对话");

        return Command.SINGLE_SUCCESS;
    }

}