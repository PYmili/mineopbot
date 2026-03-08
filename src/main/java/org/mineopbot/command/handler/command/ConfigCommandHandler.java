package org.mineopbot.command.handler.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.server.command.ServerCommandSource;
import org.mineopbot.MineOpBot;
import org.mineopbot.ai.config.AiConfig;
import org.mineopbot.ai.config.AiConfigManager;
import org.mineopbot.ai.config.AiConfigStore;
import org.mineopbot.command.handler.AiReplyHandler;

import java.util.List;

import static org.mineopbot.command.handler.MessageHelper.sendError;
import static org.mineopbot.command.handler.MessageHelper.sendMessage;

/**
 * AI配置命令处理器。
 *
 * <p>负责处理`/mineopbot config`相关的子命令，提供AI配置的管理功能，
 * 包括查看配置列表、添加新配置、删除配置和切换配置等操作。</p>
 *
 * <h2>命令结构</h2>
 * <pre>{@code
 * /mineopbot config list              - 列出所有配置
 * /mineopbot config add <名称> <密钥> <URL> <模型>  - 添加配置
 * /mineopbot config remove <名称>     - 删除配置
 * /mineopbot config switch <名称>     - 切换配置
 * }</pre>
 *
 * <h2>功能特性</h2>
 * <ul>
 *   <li>配置列表展示</li>
 *   <li>动态添加新配置</li>
 *   <li>安全删除配置</li>
 *   <li>运行时切换配置</li>
 * </ul>
 *
 * @author PYmili
 * @version 1.0
 * @since 1.0
 * @see AiConfig AI配置数据类
 * @see AiConfigManager 配置管理器
 * @see AiConfigStore 配置持久化存储
 */
public class ConfigCommandHandler {

    // ==================== 配置管理实例 ====================

    /**
     * 配置管理器实例（缓存）。
     * 用于管理当前活动的AI配置和模型。
     */
    private static AiConfigManager manager;

    /**
     * 配置存储实例（缓存）。
     * 用于持久化加载和保存AI配置。
     */
    private static AiConfigStore store;

    // ==================== 实例加载方法 ====================

    /**
     * 获取配置管理器实例。
     *
     * <p>懒加载模式，首次调用时从{@link AiReplyHandler}获取共享实例。</p>
     *
     * @return 配置管理器实例
     */
    private static AiConfigManager loadManager() {
        if (manager == null) {
            manager = AiReplyHandler.getManager();
        }
        return manager;
    }

    /**
     * 获取配置存储实例。
     *
     * <p>懒加载模式，从配置管理器获取关联的存储实例。</p>
     *
     * @return 配置存储实例
     */
    private static AiConfigStore loadStore() {
        if (store == null) {
            AiConfigManager configManager = loadManager();
            store = configManager.getStore();
        }
        return store;
    }

    // ==================== 命令执行方法 ====================

    /**
     * 执行配置列表命令。
     *
     * <p>显示所有已保存的AI配置列表，包括配置名称和总数。
     * 输出格式为美化表格形式。</p>
     *
     * <h3>处理流程</h3>
     * <ol>
     *   <li>获取配置管理器和存储实例</li>
     *   <li>加载所有配置</li>
     *   <li>格式化输出配置列表</li>
     * </ol>
     *
     * @param context 命令上下文，包含执行者信息
     * @return 命令执行状态码，成功返回{@link Command#SINGLE_SUCCESS}，
     *         服务未初始化返回0
     */
    public static int configListExecutes(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();

        // ========== 获取配置管理器 ==========
        AiConfigManager configManager = loadManager();
        if (configManager == null) {
            sendError(source, "§c错误：配置管理服务未初始化");
            return 0;
        }

        // ========== 获取配置存储 ==========
        AiConfigStore configStore = loadStore();
        if (configStore == null) {
            sendError(source, "§c错误：配置存储未初始化");
            return 0;
        }

        // ========== 加载配置列表 ==========
        List<AiConfig> configs = configStore.getAll();
        MineOpBot.LOGGER.info("ai配置列表个数：{}", configs.size());

        // ========== 格式化输出 ==========
        sendMessage(source, "§6╔═════════════════════╗");
        sendMessage(source, "§6║     \t§f§lMineOpBot §aAI配置列表(" + configs.size() + "个)§6\t");
        sendMessage(source, "§6║");

        // 遍历输出每个配置
        for (int i = 1; i <= configs.size(); i++) {
            AiConfig config = configs.get(i - 1);
            sendMessage(source, "§6║  §f" + i + ". §b" + config.getName() + "§6");
        }

        sendMessage(source, "§6╠═════════════════════╣");

        return Command.SINGLE_SUCCESS;
    }

    /**
     * 执行添加配置命令。
     *
     * <p>创建新的AI配置并保存到配置文件。如果同名配置已存在，
     * 将覆盖旧配置。</p>
     *
     * <h3>参数说明</h3>
     * <ul>
     *   <li>configName - 配置名称，用于标识和切换</li>
     *   <li>apiKey - AI服务API密钥</li>
     *   <li>baseUrl - AI服务基础URL</li>
     *   <li>modelName - AI模型名称</li>
     * </ul>
     *
     * @param context 命令上下文，包含执行者和参数
     * @return 命令执行状态码，成功返回{@link Command#SINGLE_SUCCESS}，
     *         添加失败返回0
     */
    public static int configAddExecutes(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();

        // ========== 获取命令参数 ==========
        String configName = StringArgumentType.getString(context, "configName");
        String apiKey = StringArgumentType.getString(context, "apiKey");
        String baseUrl = StringArgumentType.getString(context, "baseUrl");
        String modelName = StringArgumentType.getString(context, "modelName");

        // ========== 创建配置对象 ==========
        AiConfigStore configStore = loadStore();
        AiConfig aiConfig = new AiConfig(configName, apiKey, baseUrl, modelName);

        // ========== 保存配置 ==========
        boolean added = configStore.add(aiConfig);
        if (!added) {
            sendError(source, "§c错误：添加配置 " + configName + " 失败！");
            return 0;
        }

        sendMessage(source, "§a成功：添加新的配置");

        return Command.SINGLE_SUCCESS;
    }

    /**
     * 执行删除配置命令。
     *
     * <p>从配置文件中删除指定名称的配置。删除后会自动重置
     * {@link AiReplyHandler}的配置缓存，确保下次使用时重新加载。</p>
     *
     * @param context 命令上下文，包含执行者和参数
     * @return 命令执行状态码，成功返回{@link Command#SINGLE_SUCCESS}，
     *         删除失败（配置不存在）返回0
     */
    public static int configRemoveExecutes(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();

        // ========== 获取命令参数 ==========
        String configName = StringArgumentType.getString(context, "removedConfigName");

        // ========== 执行删除 ==========
        AiConfigStore configStore = loadStore();
        boolean removed = configStore.remove(configName);

        if (!removed) {
            sendError(source, "§c错误：删除配置 " + configName + " 失败！");
            return 0;
        }

        // ========== 重置配置缓存 ==========
        // 删除配置后需要重置，确保下次使用时重新加载
        AiReplyHandler.reset();

        sendMessage(source, "§a成功：删除配置: " + configName);

        return Command.SINGLE_SUCCESS;
    }

    /**
     * 执行切换配置命令。
     *
     * <p>将当前活动的AI配置切换为指定名称的配置。
     * 切换后，后续的AI对话将使用新配置的模型。</p>
     *
     * <h3>切换影响</h3>
     * <ul>
     *   <li>模型实例会被重新创建</li>
     *   <li>API调用将使用新的密钥和URL</li>
     *   <li>会话上下文不受影响</li>
     * </ul>
     *
     * @param context 命令上下文，包含执行者和参数
     * @return 命令执行状态码，成功返回{@link Command#SINGLE_SUCCESS}，
     *         切换失败（配置不存在）返回0
     */
    public static int configSwitchExecutes(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();

        // ========== 获取命令参数 ==========
        String configName = StringArgumentType.getString(context, "switchConfigName");

        // ========== 执行切换 ==========
        AiConfigManager configManager = loadManager();
        boolean switched = configManager.switchConfig(configName);

        if (!switched) {
            sendError(source, "§c错误：切换配置 " + configName + " 失败！");
            return 0;
        }

        sendMessage(source, "§a成功：切换配置: " + configName);

        return Command.SINGLE_SUCCESS;
    }

}